package com.ricemill.commercial.sales.service;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.commercial.sales.dto.CreateOrderRequest;
import com.ricemill.commercial.sales.dto.CreateReturnRequest;
import com.ricemill.commercial.sales.dto.DispatchLineRequest;
import com.ricemill.commercial.sales.dto.DispatchRequest;
import com.ricemill.commercial.sales.dto.DispatchResult;
import com.ricemill.commercial.sales.dto.DispatchSummary;
import com.ricemill.commercial.sales.dto.InvoiceDetail;
import com.ricemill.commercial.sales.dto.InvoiceDetailLine;
import com.ricemill.commercial.sales.dto.InvoicePrintDetails;
import com.ricemill.commercial.sales.dto.InvoiceSummary;
import com.ricemill.commercial.sales.dto.Lookups;
import com.ricemill.commercial.sales.dto.MasterOption;
import com.ricemill.commercial.sales.dto.MillState;
import com.ricemill.commercial.sales.dto.OrderDetail;
import com.ricemill.commercial.sales.dto.OrderLine;
import com.ricemill.commercial.sales.dto.OrderLineRequest;
import com.ricemill.commercial.sales.dto.OrderSummary;
import com.ricemill.commercial.sales.dto.ProductOption;
import com.ricemill.commercial.sales.dto.ReturnLineRequest;
import com.ricemill.commercial.sales.dto.ReturnResult;
import com.ricemill.commercial.sales.dto.UpdateInvoiceDraftRequest;
import com.ricemill.commercial.sales.dto.InvoiceDraftLineRequest;
import com.ricemill.commercial.sales.entity.CalculatedLine;
import com.ricemill.commercial.sales.entity.Customer;
import com.ricemill.commercial.sales.entity.InvoiceHeader;
import com.ricemill.commercial.sales.entity.InvoiceLineForReturn;
import com.ricemill.commercial.sales.entity.InvoiceResult;
import com.ricemill.commercial.sales.entity.OrderHeader;
import com.ricemill.commercial.sales.entity.OrderLineForPost;
import com.ricemill.commercial.sales.entity.PostedLine;
import com.ricemill.commercial.sales.entity.Product;
import com.ricemill.commercial.sales.entity.ProductBalance;
import com.ricemill.commercial.sales.entity.ReturnTotals;
import com.ricemill.commercial.sales.repository.SalesRepository;
import com.ricemill.commercial.persistence.CommercialRow;
import com.ricemill.administration.masters.entity.MasterRecordEntity;
import com.ricemill.operations.inventory.entity.ProductBalanceKey;
import com.ricemill.operations.inventory.entity.ProductStockBalanceEntity;
import com.ricemill.operations.inventory.repository.ProductStockBalanceRepository;
import com.ricemill.operations.inventory.service.StockBalanceLockService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Base64;
import java.util.Base64;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SalesService {
    private static final BigDecimal ZERO = new BigDecimal("0.0000");
    private final SalesRepository repository;
    private final DocumentNumberService documentNumbers;
    private final PeriodLockService periodLocks;
    private final ProductStockBalanceRepository productBalances;
    private final StockBalanceLockService stockLocks;
    private final long millId;

    public SalesService(SalesRepository repository, DocumentNumberService documentNumbers, PeriodLockService periodLocks,
                        ProductStockBalanceRepository productBalances, StockBalanceLockService stockLocks,
                        @Value("${ricemill.single-mill-id:1}") long millId) {
        this.repository = repository;
        this.documentNumbers = documentNumbers;
        this.periodLocks = periodLocks;
        this.productBalances = productBalances;
        this.stockLocks = stockLocks;
        this.millId = millId;
    }

    @Transactional(readOnly = true)
    public Lookups lookups() {
        List<MasterOption> customers = repository.findActiveMasters(millId, "CUSTOMER").stream()
            .map(record -> new MasterOption(record.getId(), record.getCode(), record.getName())).toList();
        List<ProductOption> products = repository.findActiveMasters(millId, "PRODUCT").stream()
            .map(record -> new ProductOption(record.getId(), record.getCode(), record.getName(),
                detail(record, "hsnCode"))).toList();
        List<MasterOption> warehouses = repository.findActiveMasters(millId, "WAREHOUSE").stream()
            .map(record -> new MasterOption(record.getId(), record.getCode(), record.getName())).toList();
        List<MasterOption> grades = repository.findActiveMasters(millId, "GRADE").stream()
            .map(record -> new MasterOption(record.getId(), record.getCode(), record.getName())).toList();
        String stateCode = repository.findMillStateCode(millId).orElse(null);
        return new Lookups(customers, products, warehouses, grades, stateCode);
    }

    @Transactional
    public MillState setMillState(String stateCode) {
        int updated = repository.updateMillStateCode(stateCode, millId);
        if (updated != 1) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Mill not found.");
        long userId = currentUserId();
        repository.update("Q007", millId, userId, Long.toString(millId), stateCode);
        return new MillState(stateCode);
    }

    @Transactional(readOnly = true)
    public List<OrderSummary> orders(LocalDate fromDate, LocalDate toDate) {
        validateDateRange(fromDate, toDate);
        return repository.query("Q008", (rs, row) -> new OrderSummary(rs.getLong("id"), rs.getString("order_number"),
            rs.getString("customer_name"), rs.getDate("order_date").toLocalDate(), rs.getString("status"),
            rs.getBigDecimal("total_amount"), rs.getLong("invoice_count")),
            millId, fromDate, fromDate, toDate, toDate);
    }

    @Transactional(readOnly = true)
    public OrderDetail order(long id) {
        OrderHeader header = findOrder(id, false);
        List<OrderLine> lines = repository.query("Q009", (rs, row) -> new OrderLine(rs.getLong("id"), rs.getLong("product_id"),
            rs.getString("product_code"), rs.getString("product_name"), nullableLong(rs, "grade_id"),
            rs.getString("grade_name"), rs.getLong("warehouse_id"), rs.getString("warehouse_name"),
            rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("dispatched_quantity_kg"),
            rs.getBigDecimal("rate_per_kg"), rs.getBigDecimal("discount_amount"), rs.getString("hsn_code"),
            rs.getBigDecimal("tax_rate"), rs.getBigDecimal("taxable_amount"), rs.getBigDecimal("tax_amount"),
            rs.getBigDecimal("line_total")), id);
        return header.withLines(lines);
    }

    @Transactional
    public OrderDetail createOrder(CreateOrderRequest request) {
        periodLocks.assertWritable(millId, request.orderDate(), null);
        Customer customer = customer(request.customerId(), true);
        if (request.deliveryDate() != null && request.deliveryDate().isBefore(request.orderDate())) {
            throw badRequest("The delivery date cannot precede the order date.");
        }
        BigDecimal subtotal = ZERO;
        BigDecimal discounts = ZERO;
        BigDecimal tax = ZERO;
        List<CalculatedLine> calculated = new ArrayList<>();
        Map<String, BigDecimal> requestedStock = new java.util.HashMap<>();
        int lineNo = 0;
        for (OrderLineRequest line : request.lines()) {
            requireScale(line.quantityKg(), "Quantity");
            requireScale(line.ratePerKg(), "Rate");
            requireScale(line.discountAmount(), "Discount");
            if (line.quantityKg().signum() <= 0 || line.ratePerKg().signum() < 0 || line.discountAmount().signum() < 0) {
                throw badRequest("Sales quantities, rates, and discounts must be non-negative; quantity must be positive.");
            }
            Product product = product(line.productId());
            warehouse(line.warehouseId());
            if (line.gradeId() != null) grade(line.gradeId());
            String stockKey = line.productId() + ":" + line.warehouseId();
            BigDecimal requestedQuantity = requestedStock.merge(stockKey, line.quantityKg(),
                (current, added) -> current.add(added));
            if (productBalance(line.productId(), line.warehouseId()).quantity().compareTo(requestedQuantity) < 0) {
                throw conflict("Insufficient stock for product %s in the selected warehouse.".formatted(product.name()));
            }
            BigDecimal gross = line.quantityKg().multiply(line.ratePerKg()).setScale(4, RoundingMode.HALF_UP);
            if (line.discountAmount().compareTo(gross) > 0) throw badRequest("A line discount cannot exceed its subtotal.");
            BigDecimal taxable = gross.subtract(line.discountAmount());
            BigDecimal rate = taxRate(product.code(), request.orderDate());
            BigDecimal lineTax = taxable.multiply(rate).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            BigDecimal lineTotal = taxable.add(lineTax);
            calculated.add(new CalculatedLine(++lineNo, line, product, rate, taxable, lineTax, lineTotal));
            subtotal = subtotal.add(gross);
            discounts = discounts.add(line.discountAmount());
            tax = tax.add(lineTax);
        }
        checkCreditLimit(customer, subtotal.subtract(discounts).add(tax));
        long userId = currentUserId();
        String number = documentNumbers.nextNumber(millId, "SAL", request.orderDate());
        repository.update("Q010", millId, number, customer.id(), request.orderDate(), request.deliveryDate(),
            clean(request.paymentTerms()), clean(request.remarks()), subtotal, discounts, tax,
            subtotal.subtract(discounts).add(tax), userId);
        long orderId = lastId();
        for (CalculatedLine line : calculated) {
            repository.update("Q011", orderId, line.lineNumber(), line.request().productId(), line.request().gradeId(),
                line.request().warehouseId(), line.request().quantityKg(), line.request().ratePerKg(),
                line.request().discountAmount(), line.product().hsnCode(), line.taxRate(), line.taxable(),
                line.taxAmount(), line.lineTotal());
        }
        audit(userId, "SALES_ORDER_CREATED", "sales_order", orderId, null, number);
        return order(orderId);
    }

    @Transactional
    public OrderDetail cancelOrder(long id, String reason) {
        if (reason == null || reason.isBlank() || reason.length() > 500) throw badRequest("A cancellation reason is required.");
        OrderHeader order = findOrder(id, true);
        if (!"OPEN".equals(order.status()) || order.dispatchedQuantity().signum() > 0) {
            throw conflict("Only an undispatched open sales order can be cancelled.");
        }
        periodLocks.assertWritable(millId, order.orderDate(), null);
        repository.update("Q012", id, millId);
        audit(currentUserId(), "SALES_ORDER_CANCELLED", "sales_order", id, reason.trim(), order.orderNumber());
        return order(id);
    }

    @Transactional
    public DispatchResult dispatch(long orderId, DispatchRequest request) {
        OrderHeader order = findOrder(orderId, true);
        if ("CANCELLED".equals(order.status()) || "COMPLETED".equals(order.status())) {
            throw conflict("This sales order has no quantity available for dispatch.");
        }
        periodLocks.assertWritable(millId, request.dispatchDate(), null);
        requireScale(request.grossWeightKg(), "Gross weight");
        requireScale(request.tareWeightKg(), "Tare weight");
        BigDecimal requestNet = request.grossWeightKg().subtract(request.tareWeightKg());
        BigDecimal lineTotal = request.lines().stream().map(DispatchLineRequest::quantityKg)
            .reduce(ZERO, (total, quantity) -> total.add(quantity));
        if (request.grossWeightKg().compareTo(request.tareWeightKg()) <= 0 || requestNet.compareTo(lineTotal) != 0) {
            throw badRequest("Gross minus tare weight must exactly equal the total dispatched product quantity.");
        }
        Set<Long> uniqueLines = new HashSet<>();
        Map<Long, OrderLineForPost> orderLines = new LinkedHashMap<>();
        List<ProductBalanceKey> balanceKeys = new ArrayList<>();
        Set<Long> productIds = new HashSet<>();
        for (DispatchLineRequest line : request.lines()) {
            if (!uniqueLines.add(line.salesOrderLineId())) throw badRequest("A sales order line may appear only once per dispatch.");
            requireScale(line.quantityKg(), "Dispatch quantity");
            OrderLineForPost orderLine = orderLineForPost(orderId, line.salesOrderLineId());
            if (line.quantityKg().compareTo(orderLine.ordered().subtract(orderLine.dispatched())) > 0) {
                throw conflict("Dispatch quantity exceeds the remaining quantity on the sales order.");
            }
            orderLines.put(line.salesOrderLineId(), orderLine);
            productIds.add(orderLine.productId());
            balanceKeys.add(new ProductBalanceKey(millId, orderLine.warehouseId(), orderLine.productId()));
        }
        stockLocks.lockStockMasters(millId, productIds, List.of());
        Map<ProductBalanceKey, ProductStockBalanceEntity> balances =
            stockLocks.lockProductBalances(millId, balanceKeys, true);
        Customer customer = customer(order.customerId(), true);
        String millStateCode = millStateCode();
        String customerStateCode = customerStateCode(customer.state(), customer.gstin());
        long userId = currentUserId();
        String dispatchNumber = documentNumbers.nextNumber(millId, "DIS", request.dispatchDate());
        repository.update("Q013", millId, dispatchNumber, orderId, request.dispatchDate(), request.vehicleNumber().trim().toUpperCase(Locale.ROOT),
            clean(request.driverName()), request.grossWeightKg(), request.tareWeightKg(), requestNet,
            clean(request.ewayBillNumber()), clean(request.remarks()), userId);
        long dispatchId = lastId();
        List<PostedLine> posted = new ArrayList<>();
        for (DispatchLineRequest line : request.lines()) {
            OrderLineForPost orderLine = orderLines.get(line.salesOrderLineId());
            ProductBalanceKey key = new ProductBalanceKey(millId, orderLine.warehouseId(), orderLine.productId());
            var stock = balances.get(key);
            if (stock.getQuantityKg().compareTo(line.quantityKg()) < 0) {
                throw conflict("Insufficient stock for product %s in warehouse %s.".formatted(
                    orderLine.productName(), orderLine.warehouseName()));
            }
            stock.setQuantityKg(stock.getQuantityKg().subtract(line.quantityKg()));
            productBalances.save(stock);
            BigDecimal remainingQuantity = orderLine.ordered().subtract(orderLine.dispatched());
            BigDecimal discount = line.quantityKg().compareTo(remainingQuantity) == 0
                ? orderLine.discount().subtract(orderLine.dispatchedDiscount())
                : orderLine.discount().multiply(line.quantityKg()).divide(orderLine.ordered(), 4, RoundingMode.HALF_UP);
            BigDecimal gross = orderLine.rate().multiply(line.quantityKg()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal taxable = gross.subtract(discount);
            BigDecimal effectiveTaxRate = taxRate(orderLine.productCode(), businessDate());
            BigDecimal tax = taxable.multiply(effectiveTaxRate).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            BigDecimal[] taxParts = splitTax(tax, effectiveTaxRate, millStateCode.equals(customerStateCode));
            repository.update("Q015", dispatchId, line.salesOrderLineId(), line.quantityKg(), discount,
                stock.getAverageCostPerKg());
            long dispatchLineId = lastId();
            repository.update("Q016", millId, orderLine.warehouseId(), orderLine.productId(), line.quantityKg().negate(),
                stock.getAverageCostPerKg(), dispatchLineId);
            repository.update("Q017", line.quantityKg(), discount, line.salesOrderLineId());
            posted.add(new PostedLine(line.salesOrderLineId(), orderLine.productId(), orderLine.warehouseId(),
                orderLine.hsnCode(), line.quantityKg(), orderLine.rate(), discount, taxable, effectiveTaxRate,
                taxParts[0], taxParts[1], taxParts[2], taxParts[3], taxParts[4], taxParts[5], stock.getAverageCostPerKg()));
        }
        BigDecimal remaining = repository.queryForObject("Q018", BigDecimal.class, orderId);
        String orderStatus = remaining != null && remaining.signum() == 0 ? "COMPLETED" : "PARTIALLY_DISPATCHED";
        repository.update("Q019", orderStatus, orderId);
        InvoiceResult invoice = createInvoice(order, customer, dispatchId, posted,
            millStateCode, customerStateCode);
        checkCreditLimit(customer, ZERO);
        audit(userId, "SALES_DISPATCH_POSTED", "sales_dispatch", dispatchId, null, dispatchNumber);
        return new DispatchResult(dispatchId, dispatchNumber, invoice.id(), invoice.invoiceNumber(),
            requestNet, orderStatus, invoice.totalAmount());
    }

    @Transactional(readOnly = true)
    public List<InvoiceSummary> invoices() {
        return repository.query("Q020", (rs, row) -> new InvoiceSummary(rs.getLong("id"), rs.getString("invoice_number"),
            date(rs, "invoice_date"), rs.getString("customer_name"), rs.getBigDecimal("total_amount"),
            rs.getString("status"), rs.getString("dispatch_number")), millId);
    }

    @Transactional(readOnly = true)
    public List<DispatchSummary> dispatches() {
        return repository.query("Q021", (rs, row) -> new DispatchSummary(rs.getLong("id"), rs.getString("dispatch_number"),
            rs.getDate("dispatch_date").toLocalDate(), rs.getString("order_number"), rs.getString("customer_name"),
            rs.getString("vehicle_number"), rs.getString("driver_name"), rs.getBigDecimal("net_weight_kg"),
            rs.getString("eway_bill_number"), rs.getString("invoice_number"), rs.getBigDecimal("total_amount")), millId);
    }

    @Transactional(readOnly = true)
    public InvoiceDetail invoiceDetail(long id) {
        InvoiceDetail header;
        try {
            header = repository.queryForObject("Q022", (rs, row) -> new InvoiceDetail(rs.getLong("id"), rs.getString("invoice_number"),
                date(rs, "invoice_date"), rs.getString("customer_name"), rs.getString("customer_gstin"),
                rs.getString("customer_state_code"), rs.getString("mill_state_code"),
                rs.getBigDecimal("subtotal_amount"), rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("taxable_amount"), rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"),
                rs.getBigDecimal("igst_amount"), rs.getBigDecimal("round_off_amount"), rs.getBigDecimal("total_amount"),
                rs.getLong("dispatch_id"), rs.getString("dispatch_number"), rs.getString("vehicle_number"),
                rs.getString("eway_bill_number"), rs.getString("status"), rs.getString("remarks"), List.of(),
                printDetails(rs), IndianAmountInWords.convert(rs.getBigDecimal("total_amount"))), id, millId);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found.");
        }
        List<InvoiceDetailLine> lines = repository.query("Q023", (rs, row) -> new InvoiceDetailLine(rs.getLong("id"), rs.getString("product_code"),
            rs.getString("product_name"), rs.getLong("warehouse_id"), rs.getString("warehouse_name"),
            rs.getString("hsn_code"), rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("rate_per_kg"),
            rs.getBigDecimal("discount_amount"), rs.getBigDecimal("taxable_amount"), rs.getBigDecimal("tax_rate"),
            rs.getBigDecimal("cgst_rate"), rs.getBigDecimal("sgst_rate"), rs.getBigDecimal("igst_rate"),
            rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"), rs.getBigDecimal("igst_amount"),
            rs.getBigDecimal("line_total"), rs.getBigDecimal("returnable_quantity_kg")), id);
        return header.withLines(lines);
    }

    @Transactional
    public ReturnResult returnStock(long invoiceId, CreateReturnRequest request) {
        periodLocks.assertWritable(millId, request.returnDate(), null);
        InvoiceHeader invoice = invoice(invoiceId, true);
        if (!"POSTED".equals(invoice.status())) throw conflict("Only a posted invoice can be returned.");
        Set<Long> uniqueLines = new HashSet<>();
        Map<Long, InvoiceLineForReturn> invoiceLines = new LinkedHashMap<>();
        List<ProductBalanceKey> balanceKeys = new ArrayList<>();
        Set<Long> productIds = new HashSet<>();
        for (ReturnLineRequest line : request.lines()) {
            if (line.invoiceLineId() <= 0 || !uniqueLines.add(line.invoiceLineId())) {
                throw badRequest("Each valid invoice line may appear only once in a return.");
            }
            requireScale(line.quantityKg(), "Return quantity");
            InvoiceLineForReturn invoiceLine = invoiceLineForReturn(invoiceId, line.invoiceLineId());
            invoiceLines.put(line.invoiceLineId(), invoiceLine);
            productIds.add(invoiceLine.productId());
            balanceKeys.add(new ProductBalanceKey(millId, invoiceLine.warehouseId(), invoiceLine.productId()));
        }
        stockLocks.lockStockMasters(millId, productIds, List.of());
        Map<ProductBalanceKey, ProductStockBalanceEntity> balances =
            stockLocks.lockProductBalances(millId, balanceKeys, true);
        long userId = currentUserId();
        String returnNumber = documentNumbers.nextNumber(millId, "RET", request.returnDate());
        repository.update("Q024", millId, returnNumber, invoiceId, request.returnDate(), request.reason().trim(), userId);
        long returnId = lastId();
        BigDecimal totalReturned = ZERO;
        BigDecimal creditAmount = ZERO;
        for (ReturnLineRequest line : request.lines()) {
            InvoiceLineForReturn invoiceLine = invoiceLines.get(line.invoiceLineId());
            ReturnTotals alreadyReturned = repository.queryForObject("Q025", (rs, row) -> new ReturnTotals(rs.getBigDecimal("quantity"), rs.getBigDecimal("taxable"),
                rs.getBigDecimal("cgst"), rs.getBigDecimal("sgst"), rs.getBigDecimal("igst"), rs.getBigDecimal("total")),
                line.invoiceLineId());
            BigDecimal remainingInvoiceQuantity = invoiceLine.quantity().subtract(alreadyReturned.quantity());
            if (line.quantityKg().compareTo(remainingInvoiceQuantity) > 0) {
                throw conflict("Return quantity exceeds the invoiced quantity not yet returned.");
            }
            boolean finalReturn = line.quantityKg().compareTo(remainingInvoiceQuantity) == 0;
            BigDecimal taxableReturn = proratedAmount(invoiceLine.taxable(), invoiceLine.quantity(),
                line.quantityKg(), finalReturn, alreadyReturned.taxable());
            BigDecimal cgstReturn = proratedAmount(invoiceLine.cgst(), invoiceLine.quantity(),
                line.quantityKg(), finalReturn, alreadyReturned.cgst());
            BigDecimal sgstReturn = proratedAmount(invoiceLine.sgst(), invoiceLine.quantity(),
                line.quantityKg(), finalReturn, alreadyReturned.sgst());
            BigDecimal igstReturn = proratedAmount(invoiceLine.igst(), invoiceLine.quantity(),
                line.quantityKg(), finalReturn, alreadyReturned.igst());
            BigDecimal lineCredit = proratedAmount(invoiceLine.totalAmount(), invoiceLine.quantity(),
                line.quantityKg(), finalReturn, alreadyReturned.total());
            repository.update("Q026", returnId, line.invoiceLineId(), line.quantityKg(), invoiceLine.unitCost(), taxableReturn,
                cgstReturn, sgstReturn, igstReturn, lineCredit);
            long returnLineId = lastId();
            ProductBalanceKey key = new ProductBalanceKey(millId, invoiceLine.warehouseId(), invoiceLine.productId());
            var stock = balances.get(key);
            BigDecimal nextAverage = stock.getQuantityKg().multiply(stock.getAverageCostPerKg())
                .add(line.quantityKg().multiply(invoiceLine.unitCost()))
                .divide(stock.getQuantityKg().add(line.quantityKg()), 4, RoundingMode.HALF_UP);
            stock.setQuantityKg(stock.getQuantityKg().add(line.quantityKg()));
            stock.setAverageCostPerKg(nextAverage);
            productBalances.save(stock);
            repository.update("Q029", millId, invoiceLine.warehouseId(), invoiceLine.productId(), line.quantityKg(),
                invoiceLine.unitCost(), returnLineId);
            totalReturned = totalReturned.add(line.quantityKg());
            creditAmount = creditAmount.add(lineCredit);
        }
        repository.update("Q030", creditAmount, returnId);
        audit(userId, "SALES_RETURN_POSTED", "sales_return", returnId, request.reason().trim(), returnNumber);
        return new ReturnResult(returnId, returnNumber, invoice.invoiceNumber(), totalReturned, creditAmount);
    }

    private InvoiceResult createInvoice(OrderHeader order, Customer customer, long dispatchId, List<PostedLine> lines,
                                        String millState, String customerState) {
        BigDecimal subtotal = ZERO;
        BigDecimal discount = ZERO;
        BigDecimal taxable = ZERO;
        BigDecimal cgst = ZERO;
        BigDecimal sgst = ZERO;
        BigDecimal igst = ZERO;
        for (PostedLine line : lines) {
            subtotal = subtotal.add(line.quantity().multiply(line.rate()).setScale(4, RoundingMode.HALF_UP));
            discount = discount.add(line.discount());
            taxable = taxable.add(line.taxable());
            cgst = cgst.add(line.cgst());
            sgst = sgst.add(line.sgst());
            igst = igst.add(line.igst());
        }
        BigDecimal raw = taxable.add(cgst).add(sgst).add(igst);
        BigDecimal total = raw.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundOff = total.subtract(raw).setScale(4, RoundingMode.HALF_UP);
        repository.update("Q031", millId, null, order.id(), dispatchId, null, customer.id(), clean(customer.gstin()),
            customerState, millState, subtotal, discount, taxable, cgst, sgst, igst, roundOff, total);
        long invoiceId = lastId();
        for (PostedLine line : lines) {
            repository.update("Q032", invoiceId, line.orderLineId(), line.productId(), line.warehouseId(), line.hsnCode(),
                line.quantity(), line.rate(), line.discount(), line.taxable(), line.taxRate(),
                line.cgstRate(), line.sgstRate(), line.igstRate(), line.cgst(), line.sgst(), line.igst(),
                line.taxable().add(line.cgst()).add(line.sgst()).add(line.igst()));
        }
        return new InvoiceResult(invoiceId, null, total);
    }

    private Customer customer(long id, boolean forInvoice) {
        var result = forInvoice ? repository.findActiveMasterForUpdate(id, millId, "CUSTOMER")
            : repository.findActiveMaster(id, millId, "CUSTOMER");
        return result.map(record -> new Customer(record.getId(), record.getName(), detail(record, "state"),
            detail(record, "gstNumber"), decimalDetail(record, "creditLimit"))).orElseThrow(() -> {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                forInvoice ? "The sales customer is no longer active." : "Customer not found.");
        });
    }

    private Product product(long id) {
        return repository.findActiveMaster(id, millId, "PRODUCT")
            .map(record -> new Product(record.getId(), record.getCode(), record.getName(), detail(record, "hsnCode")))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found or inactive."));
    }

    private void warehouse(long id) {
        if (repository.countActiveMasters(id, millId, "WAREHOUSE") == 0) throw badRequest("Select an active warehouse.");
    }

    private void grade(long id) {
        if (repository.countActiveMasters(id, millId, "GRADE") == 0) throw badRequest("Select an active grade.");
    }

    private BigDecimal taxRate(String productCode, LocalDate date) {
        return SalesTaxRuleSelector.taxRate(repository.findActiveMasters(millId, "TAX_RULE"), productCode, date);
    }

    private void checkCreditLimit(Customer customer, BigDecimal newAmount) {
        if (customer.creditLimit() == null || customer.creditLimit().signum() <= 0) return;
        BigDecimal exposure = repository.queryForObject("Q039", BigDecimal.class, millId, customer.id(), millId, customer.id());
        if (exposure.add(newAmount).compareTo(customer.creditLimit()) > 0) {
            throw conflict("The order would exceed the customer's configured credit limit.");
        }
    }

    private String millStateCode() {
        String stateCode = repository.findMillStateCode(millId).orElse(null);
        if (stateCode == null || !stateCode.matches("[0-9]{2}")) {
            throw badRequest("Configure the mill's two-digit GST state code before posting an invoice.");
        }
        return stateCode;
    }

    private static String customerStateCode(String state, String gstin) {
        if (gstin != null && gstin.matches("[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z][A-Z0-9]Z[A-Z0-9]")) return gstin.substring(0, 2);
        if (state == null || state.isBlank()) throw badRequest("Set the customer's state or valid GSTIN before invoicing.");
        String normalized = state.trim().toUpperCase(Locale.ROOT);
        if (normalized.matches("[0-9]{2}")) return normalized;
        Map<String, String> states = Map.ofEntries(
            Map.entry("JAMMU AND KASHMIR", "01"), Map.entry("HIMACHAL PRADESH", "02"),
            Map.entry("PUNJAB", "03"), Map.entry("CHANDIGARH", "04"), Map.entry("UTTARAKHAND", "05"),
            Map.entry("HARYANA", "06"), Map.entry("DELHI", "07"), Map.entry("RAJASTHAN", "08"),
            Map.entry("UTTAR PRADESH", "09"), Map.entry("BIHAR", "10"), Map.entry("SIKKIM", "11"),
            Map.entry("ARUNACHAL PRADESH", "12"), Map.entry("NAGALAND", "13"), Map.entry("MANIPUR", "14"),
            Map.entry("MIZORAM", "15"), Map.entry("TRIPURA", "16"), Map.entry("MEGHALAYA", "17"),
            Map.entry("ASSAM", "18"), Map.entry("WEST BENGAL", "19"), Map.entry("JHARKHAND", "20"),
            Map.entry("ODISHA", "21"), Map.entry("CHHATTISGARH", "22"), Map.entry("MADHYA PRADESH", "23"),
            Map.entry("GUJARAT", "24"), Map.entry("DAMAN AND DIU", "25"), Map.entry("DADRA AND NAGAR HAVELI", "26"),
            Map.entry("MAHARASHTRA", "27"), Map.entry("ANDHRA PRADESH", "28"), Map.entry("KARNATAKA", "29"),
            Map.entry("GOA", "30"), Map.entry("LAKSHADWEEP", "31"), Map.entry("KERALA", "32"),
            Map.entry("TAMIL NADU", "33"), Map.entry("PUDUCHERRY", "34"), Map.entry("ANDAMAN AND NICOBAR ISLANDS", "35"),
            Map.entry("TELANGANA", "36"), Map.entry("ANDHRA PRADESH (NEW)", "37"), Map.entry("LADAKH", "38")
        );
        String code = states.get(normalized);
        if (code == null) throw badRequest("The customer's state must be a supported Indian state name, code, or valid GSTIN.");
        return code;
    }

    private OrderHeader findOrder(long id, boolean lock) {
        try {
            return repository.queryForObject((lock ? "Q041" : "Q040"), (rs, row) -> new OrderHeader(rs.getLong("id"),
                rs.getString("order_number"), rs.getLong("customer_id"), rs.getString("customer_name"),
                date(rs, "order_date"), rs.getString("status"), rs.getBigDecimal("total_amount"),
                rs.getBigDecimal("dispatched_quantity"), List.of()), id, millId);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Sales order not found.");
        }
    }

    private OrderLineForPost orderLineForPost(long orderId, long lineId) {
        try {
            return repository.queryForObject("Q042", (rs, row) -> new OrderLineForPost(rs.getLong("id"), rs.getLong("product_id"),
                rs.getString("product_code"), rs.getString("product_name"),
                rs.getLong("warehouse_id"), rs.getString("warehouse_name"),
                rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("dispatched_quantity_kg"),
                rs.getBigDecimal("rate_per_kg"), rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("dispatched_discount_amount"), rs.getString("hsn_code"),
                rs.getBigDecimal("tax_rate")), lineId, orderId);
        } catch (EmptyResultDataAccessException exception) {
            throw badRequest("A dispatch line must belong to this sales order.");
        }
    }

    private ProductBalance productBalance(long productId, long warehouseId) {
        List<ProductBalance> values = repository.query("Q043", (rs, row) -> new ProductBalance(
            rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("average_cost_per_kg")),
            millId, warehouseId, productId);
        return values.stream().findFirst().orElse(new ProductBalance(ZERO, ZERO));
    }

    @Transactional
    public InvoiceDetail updateDraftInvoice(long invoiceId, UpdateInvoiceDraftRequest request) {
        if (request == null || request.lines() == null || request.lines().isEmpty()
            || request.lines().size() > 100) throw badRequest("At least one invoice draft line is required.");
        if (request.remarks() != null && request.remarks().length() > 1000) {
            throw badRequest("Invoice remarks must be at most 1000 characters.");
        }
        InvoiceHeader header = invoice(invoiceId, true);
        if (!"DRAFT".equals(header.status())) throw conflict("Only a draft invoice can be edited.");
        Customer customer = customer(header.customerId(), true);
        List<InvoiceLineRecalc> existing = repository.query("Q052",
            (rs, row) -> new InvoiceLineRecalc(rs.getLong("id"), rs.getBigDecimal("quantity_kg"),
                rs.getBigDecimal("rate_per_kg"), rs.getBigDecimal("discount_amount"),
                rs.getString("product_code")), invoiceId);
        Map<Long, InvoiceDraftLineRequest> edits = new LinkedHashMap<>();
        for (InvoiceDraftLineRequest line : request.lines()) {
            if (line.invoiceLineId() <= 0 || edits.containsKey(line.invoiceLineId())) {
                throw badRequest("Each invoice line may appear only once.");
            }
            requireScale(line.ratePerKg(), "Draft invoice rate");
            requireScale(line.discountAmount(), "Draft invoice discount");
            if (line.ratePerKg().signum() < 0 || line.discountAmount().signum() < 0) {
                throw badRequest("Draft invoice rates and discounts must be non-negative.");
            }
            edits.put(line.invoiceLineId(), line);
        }
        if (edits.size() != existing.size() || existing.stream().anyMatch(line -> !edits.containsKey(line.id()))) {
            throw badRequest("The draft must include every invoice line exactly once.");
        }
        BigDecimal subtotal = ZERO, discount = ZERO, taxable = ZERO, cgst = ZERO, sgst = ZERO, igst = ZERO;
        for (InvoiceLineRecalc line : existing) {
            InvoiceDraftLineRequest edit = edits.get(line.id());
            BigDecimal gross = line.quantity().multiply(edit.ratePerKg()).setScale(4, RoundingMode.HALF_UP);
            if (edit.discountAmount().compareTo(gross) > 0) throw badRequest("Line discount cannot exceed gross line amount.");
            BigDecimal lineDiscount = edit.discountAmount().setScale(4, RoundingMode.HALF_UP);
            BigDecimal lineTaxable = gross.subtract(lineDiscount).setScale(4, RoundingMode.HALF_UP);
            BigDecimal taxRate = taxRate(line.productCode(), businessDate());
            BigDecimal tax = lineTaxable.multiply(taxRate).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            BigDecimal[] parts = splitTax(tax, taxRate, header.millStateCode().equals(header.customerStateCode()));
            subtotal = subtotal.add(gross);
            discount = discount.add(lineDiscount);
            taxable = taxable.add(lineTaxable);
            cgst = cgst.add(parts[3]);
            sgst = sgst.add(parts[4]);
            igst = igst.add(parts[5]);
            repository.update("Q053", edit.ratePerKg().setScale(4, RoundingMode.HALF_UP), lineDiscount,
                lineTaxable, taxRate, parts[0], parts[1], parts[2], parts[3], parts[4], parts[5],
                lineTaxable.add(parts[3]).add(parts[4]).add(parts[5]).setScale(4, RoundingMode.HALF_UP),
                line.id(), invoiceId);
        }
        BigDecimal raw = taxable.add(cgst).add(sgst).add(igst);
        BigDecimal total = raw.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundOff = total.subtract(raw).setScale(4, RoundingMode.HALF_UP);
        repository.update("Q065", subtotal, discount, taxable, cgst, sgst, igst, roundOff, total,
            request.remarks() == null ? null : request.remarks().trim(), invoiceId, millId);
        checkCreditLimit(customer, ZERO);
        repository.update("Q066", millId, currentUserId(), invoiceId,
            request.remarks() == null ? null : request.remarks().trim(), invoiceId);
        return invoiceDetail(invoiceId);
    }

    @Transactional
    public InvoiceDetail finalizeInvoice(long invoiceId) {
        InvoiceHeader header = invoice(invoiceId, true);
        if ("POSTED".equals(header.status())) return invoiceDetail(invoiceId);
        if (!"DRAFT".equals(header.status())) throw conflict("Only a draft invoice can be finalized.");
        Customer customer = customer(header.customerId(), true);
        String finalizeMillStateCode = millStateCode();
        String finalizeCustomerStateCode = customerStateCode(customer.state(), customer.gstin());
        LocalDate finalizeDate = businessDate();
        periodLocks.assertWritable(millId, finalizeDate, null);
        LocalDate latestDate = repository.query("Q051",
            (rs, row) -> rs.getDate("latest_date").toLocalDate(), millId).stream().findFirst().orElse(null);
        if (latestDate != null && latestDate.isAfter(finalizeDate)) {
            throw conflict("Invoice finalization date cannot be before the latest finalized invoice date.");
        }
        BigDecimal subtotal = ZERO, discount = ZERO, taxable = ZERO, cgst = ZERO, sgst = ZERO, igst = ZERO;
        List<InvoiceLineRecalc> existing = repository.query("Q052",
            (rs, row) -> new InvoiceLineRecalc(rs.getLong("id"), rs.getBigDecimal("quantity_kg"),
                rs.getBigDecimal("rate_per_kg"), rs.getBigDecimal("discount_amount"),
                rs.getString("product_code")), invoiceId);
        for (InvoiceLineRecalc line : existing) {
            BigDecimal gross = line.quantity().multiply(line.rate()).setScale(4, RoundingMode.HALF_UP);
            if (line.discount().compareTo(gross) > 0) throw conflict("Draft line discount exceeds gross line amount.");
            BigDecimal lineTaxable = gross.subtract(line.discount()).setScale(4, RoundingMode.HALF_UP);
            BigDecimal taxRate = taxRate(line.productCode(), finalizeDate);
            BigDecimal tax = lineTaxable.multiply(taxRate).divide(new BigDecimal("100"), 4, RoundingMode.HALF_UP);
            BigDecimal[] parts = splitTax(tax, taxRate, finalizeMillStateCode.equals(finalizeCustomerStateCode));
            subtotal = subtotal.add(gross);
            discount = discount.add(line.discount());
            taxable = taxable.add(lineTaxable);
            cgst = cgst.add(parts[3]);
            sgst = sgst.add(parts[4]);
            igst = igst.add(parts[5]);
            repository.update("Q053", line.rate(), line.discount(), lineTaxable, taxRate, parts[0],
                parts[1], parts[2], parts[3], parts[4], parts[5],
                lineTaxable.add(parts[3]).add(parts[4]).add(parts[5]).setScale(4, RoundingMode.HALF_UP),
                line.id(), invoiceId);
        }
        BigDecimal raw = taxable.add(cgst).add(sgst).add(igst);
        BigDecimal total = raw.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundOff = total.subtract(raw).setScale(4, RoundingMode.HALF_UP);
        String invoiceNumber = documentNumbers.nextNumber(millId, "INV", finalizeDate);
        int updated = repository.update("Q054", invoiceNumber, finalizeDate, clean(customer.gstin()),
            finalizeCustomerStateCode, finalizeMillStateCode, subtotal, discount, taxable,
            cgst, sgst, igst, roundOff, total, invoiceId, millId);
        if (updated != 1) throw conflict("Invoice finalization changed concurrently.");
        if (repository.update("Q067", invoiceId, millId) != 1) {
            throw new IllegalStateException("Could not save the finalized invoice print details.");
        }
        checkCreditLimit(customer, ZERO);
        audit(currentUserId(), "SALES_INVOICE_FINALIZED", "sales_invoice", invoiceId,
            null, "Invoice " + invoiceNumber);
        return invoiceDetail(invoiceId);
    }

    @Transactional
    public InvoiceDetail cancelDispatch(long dispatchId, String reason) {
        if (reason == null || reason.isBlank()) throw badRequest("A dispatch cancellation reason is required.");
        if (reason.trim().length() > 500) throw badRequest("Cancellation reason must be at most 500 characters.");
        List<CancelInvoiceRow> rows = repository.query("Q057",
            (rs, row) -> new CancelInvoiceRow(rs.getLong("id"), rs.getString("status"),
                rs.getString("dispatch_status"), rs.getDate("dispatch_date").toLocalDate()),
            dispatchId, millId);
        if (rows.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Dispatch not found.");
        CancelInvoiceRow row = rows.get(0);
        if (!"DRAFT".equals(row.invoiceStatus())) throw conflict("Only a draft dispatch invoice can be cancelled.");
        if (!"POSTED".equals(row.dispatchStatus())) throw conflict("This dispatch has already been cancelled.");
        periodLocks.assertWritable(millId, row.dispatchDate(), null);
        Long actorId = currentUserId();
        List<CancelDispatchLine> lines = repository.query("Q058",
            (rs, i) -> new CancelDispatchLine(rs.getLong("id"), rs.getLong("sales_order_line_id"),
                rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("discount_amount"),
                rs.getBigDecimal("unit_cost_per_kg"),
                rs.getLong("warehouse_id"), rs.getLong("product_id")), dispatchId);
        Set<ProductBalanceKey> keys = new HashSet<>();
        for (CancelDispatchLine line : lines) keys.add(new ProductBalanceKey(millId, line.warehouseId(), line.productId()));
        Map<ProductBalanceKey, ProductStockBalanceEntity> balances =
            stockLocks.lockProductBalances(millId, new ArrayList<>(keys), true);
        for (CancelDispatchLine line : lines) {
            ProductBalanceKey key = new ProductBalanceKey(millId, line.warehouseId(), line.productId());
            ProductStockBalanceEntity stock = balances.get(key);
            if (stock == null) throw conflict("Product stock balance not found for cancellation.");
            BigDecimal nextQuantity = stock.getQuantityKg().add(line.quantity());
            BigDecimal nextAverage = nextQuantity.signum() == 0 ? stock.getAverageCostPerKg()
                : stock.getQuantityKg().multiply(stock.getAverageCostPerKg())
                    .add(line.quantity().multiply(line.unitCost())).divide(nextQuantity, 4, RoundingMode.HALF_UP);
            stock.setQuantityKg(nextQuantity);
            stock.setAverageCostPerKg(nextAverage);
            productBalances.save(stock);
            repository.update("Q060", line.quantity(), line.discountAmount(), line.orderLineId());
            repository.update("Q063", millId, line.warehouseId(), line.productId(),
                line.quantity(), line.unitCost(), line.dispatchLineId());
        }
        if (repository.update("Q061", actorId, reason.trim(), dispatchId, millId) != 1) {
            throw conflict("This dispatch changed concurrently.");
        }
        if (repository.update("Q062", row.invoiceId(), millId) != 1) {
            throw conflict("The draft invoice changed concurrently.");
        }
        repository.update("Q064", dispatchId);
        audit(actorId, "SALES_DISPATCH_CANCELLED", "sales_dispatch", dispatchId, null, reason.trim());
        return invoiceDetail(row.invoiceId());
    }

    private record InvoiceLineRecalc(long id, BigDecimal quantity, BigDecimal rate, BigDecimal discount,
                                     String productCode) {}
    private record CancelInvoiceRow(long invoiceId, String invoiceStatus, String dispatchStatus, LocalDate dispatchDate) {}
    private record CancelDispatchLine(long dispatchLineId, long orderLineId, BigDecimal quantity,
                                      BigDecimal discountAmount, BigDecimal unitCost,
                                      long warehouseId, long productId) {}

    private static InvoicePrintDetails printDetails(CommercialRow row) {
        String contentType = row.getString("seller_logo_content_type");
        byte[] logo = row.getBytes("seller_logo_data");
        String logoDataUrl = logo == null || logo.length == 0 || contentType == null
            ? null : "data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(logo);
        return new InvoicePrintDetails(
            new InvoicePrintDetails.Seller(row.getString("seller_name"), row.getString("seller_address"),
                row.getString("seller_gstin"), row.getString("seller_state_code"), row.getString("seller_phone"),
                row.getString("seller_bank_name"), row.getString("seller_bank_account_number"),
                row.getString("seller_bank_ifsc"), logoDataUrl),
            new InvoicePrintDetails.Buyer(row.getString("customer_name"), row.getString("buyer_address"),
                row.getString("customer_gstin"), row.getString("buyer_state_name"),
                row.getString("buyer_state_code")),
            row.getBoolean("print_snapshot_available"));
    }

    private InvoiceHeader invoice(long id, boolean lock) {
        try {
            return repository.queryForObject((lock ? "Q046" : "Q045"), (rs, row) -> new InvoiceHeader(rs.getLong("id"),
                rs.getString("invoice_number"), rs.getString("status"), rs.getLong("dispatch_id"),
                rs.getDate("dispatch_date").toLocalDate(), rs.getLong("customer_id"),
                rs.getString("customer_gstin"), rs.getString("customer_state_code"),
                rs.getString("mill_state_code"), rs.getString("remarks")), id, millId);
        } catch (EmptyResultDataAccessException exception) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found.");
        }
    }

    private InvoiceLineForReturn invoiceLineForReturn(long invoiceId, long invoiceLineId) {
        try {
            return repository.queryForObject("Q047", (rs, row) -> new InvoiceLineForReturn(rs.getLong("id"), rs.getLong("product_id"),
                rs.getLong("warehouse_id"), rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("unit_cost_per_kg"),
                rs.getBigDecimal("taxable_amount"), rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"),
                rs.getBigDecimal("igst_amount"), rs.getBigDecimal("line_total")),
                invoiceLineId, invoiceId);
        } catch (EmptyResultDataAccessException exception) {
            throw badRequest("A return line must belong to the selected invoice.");
        }
    }

    public static BigDecimal[] splitTax(BigDecimal tax, BigDecimal rate, boolean intraState) {
        if (intraState) {
            BigDecimal halfRate = rate.divide(new BigDecimal("2"), 4, RoundingMode.HALF_UP);
            BigDecimal halfAmount = tax.divide(new BigDecimal("2"), 4, RoundingMode.HALF_UP);
            return new BigDecimal[] {halfRate, halfRate, ZERO, halfAmount, tax.subtract(halfAmount), ZERO};
        }
        return new BigDecimal[] {ZERO, ZERO, rate, ZERO, ZERO, tax};
    }

    private static BigDecimal proratedAmount(BigDecimal total, BigDecimal originalQuantity, BigDecimal returnedQuantity,
                                             boolean finalReturn, BigDecimal previouslyCredited) {
        return finalReturn ? total.subtract(previouslyCredited)
            : total.multiply(returnedQuantity).divide(originalQuantity, 4, RoundingMode.HALF_UP);
    }

    private long lastId() {
        Long id = repository.queryForObject("Q048", Long.class);
        if (id == null) throw new IllegalStateException("The database did not return the generated sales identifier.");
        return id;
    }

    private long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated user is required.");
        }
        Long id = repository.findUserIdByUsername(authentication.getName()).orElse(null);
        if (id == null) throw new AccessDeniedException("The authenticated user was not found.");
        return id;
    }

    private void audit(long actorId, String action, String entityType, long entityId, String reason, String reference) {
        repository.update("Q050", millId, actorId, action, entityType, Long.toString(entityId), reference, reason);
    }

    private static String detail(MasterRecordEntity record, String name) {
        Object value = record.getDetails().get(name);
        return value == null ? null : value.toString();
    }

    private static BigDecimal decimalDetail(MasterRecordEntity record, String name) {
        String value = detail(record, name);
        return value == null || value.isBlank() || "null".equals(value) ? null : new BigDecimal(value);
    }

    private static void requireScale(BigDecimal value, String label) {
        try {
            value.setScale(4, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw badRequest(label + " may have at most four decimal places.");
        }
    }

    private static LocalDate date(CommercialRow rs, String column) {
        java.sql.Date value = rs.getDate(column);
        return value == null ? null : value.toLocalDate();
    }

    private static LocalDate businessDate() {
        return LocalDate.now(java.time.ZoneId.of("Asia/Kolkata"));
    }

    private static Long nullableLong(CommercialRow rs, String column) {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static void validateDateRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) throw badRequest("The start date must not be after the end date.");
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }


}
