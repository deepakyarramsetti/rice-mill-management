package com.ricemill.commercial.finance.service;

import com.ricemill.administration.document.service.DocumentNumberService;
import com.ricemill.commercial.finance.dto.AgeingSummary;
import com.ricemill.commercial.finance.dto.AllocationRequest;
import com.ricemill.commercial.finance.dto.BatchOption;
import com.ricemill.commercial.finance.dto.BrokerPaymentRequest;
import com.ricemill.commercial.finance.dto.CashBookEntry;
import com.ricemill.commercial.finance.dto.CustomerReceiptRequest;
import com.ricemill.commercial.finance.dto.DocumentBalance;
import com.ricemill.commercial.finance.dto.ExpenseRequest;
import com.ricemill.commercial.finance.dto.ExpenseSummary;
import com.ricemill.commercial.finance.dto.GstReport;
import com.ricemill.commercial.finance.dto.GstReportLine;
import com.ricemill.commercial.finance.dto.Lookups;
import com.ricemill.commercial.finance.dto.MasterOption;
import com.ricemill.commercial.finance.dto.OutstandingSummary;
import com.ricemill.commercial.finance.dto.PaymentSummary;
import com.ricemill.commercial.finance.dto.SupplierPaymentRequest;
import com.ricemill.commercial.finance.entity.BrokerPayment;
import com.ricemill.commercial.finance.entity.CommissionBalance;
import com.ricemill.commercial.finance.entity.CustomerReceipt;
import com.ricemill.commercial.finance.entity.GstTotals;
import com.ricemill.commercial.finance.entity.InvoiceBalance;
import com.ricemill.commercial.finance.entity.PurchaseBalance;
import com.ricemill.commercial.finance.entity.SupplierPayment;
import com.ricemill.commercial.finance.rules.FinanceRules;
import com.ricemill.commercial.finance.repository.FinanceRepository;
import com.ricemill.administration.period.service.PeriodLockService;
import com.ricemill.commercial.persistence.CommercialRow;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FinanceService {
    private static final BigDecimal ZERO = new BigDecimal("0.0000");
    private static final Set<String> PAYMENT_MODES = Set.of("CASH", "BANK_TRANSFER", "UPI", "CHEQUE", "OTHER");
    private static final Set<String> EXPENSE_CATEGORIES = Set.of(
        "ELECTRICITY", "LABOUR", "TRANSPORT", "MAINTENANCE", "PACKING_MATERIALS", "MACHINERY", "OTHER"
    );
    private final FinanceRepository repository;
    private final DocumentNumberService documentNumbers;
    private final PeriodLockService periodLocks;
    private final long millId;
    private final ZoneId businessZone;

    public FinanceService(FinanceRepository repository, DocumentNumberService documentNumbers, PeriodLockService periodLocks,
                          @Value("${ricemill.single-mill-id:1}") long millId,
                          @Value("${ricemill.timezone:Asia/Kolkata}") String businessTimezone) {
        this.repository = repository;
        this.documentNumbers = documentNumbers;
        this.periodLocks = periodLocks;
        this.millId = millId;
        this.businessZone = ZoneId.of(businessTimezone);
    }

    @Transactional(readOnly = true)
    public Lookups lookups() {
        Set<String> permissions = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .map(authority -> authority.getAuthority()).collect(java.util.stream.Collectors.toSet());
        boolean allParties = permissions.contains("PAYMENT_RECORD") || permissions.contains("REPORT_VIEW_FINANCIAL");
        return new Lookups(
            allParties || permissions.contains("SUPPLIER_PAYMENT_RECORD") ? masters("SUPPLIER") : List.of(),
            allParties || permissions.contains("BROKER_PAYMENT_RECORD") ? masters("BROKER") : List.of(),
            allParties || permissions.contains("CUSTOMER_RECEIPT_RECORD") ? masters("CUSTOMER") : List.of(),
            PAYMENT_MODES.stream().sorted().toList(), EXPENSE_CATEGORIES.stream().sorted().toList(),
            permissions.contains("EXPENSE_MANAGE")
                ? repository.findInProgressBatches(millId).stream()
                    .map(batch -> new BatchOption(batch.getId(), batch.getBatchNumber())).toList()
                : List.of()
        );
    }

    @Transactional
    public PaymentSummary createSupplierPayment(SupplierPaymentRequest request) {
        validateAmount(request.amount(), true);
        LocalDate paymentDate = requireDate(request.paymentDate());
        String mode = paymentMode(request.paymentMode());
        requireMaster(request.supplierId(), "SUPPLIER");
        periodLocks.assertWritable(millId, paymentDate, null);
        long actor = currentUserId();
        String number = documentNumbers.nextNumber(millId, "SPAY", paymentDate);
        repository.update("Q002", millId, number, request.supplierId(), paymentDate, request.amount(), mode,
            clean(request.referenceNumber()), clean(request.remarks()), actor);
        long id = lastInsertId();
        applySupplierAllocations(id, request.supplierId(), request.amount(), ZERO, request.allocations());
        audit(actor, "SUPPLIER_PAYMENT_POSTED", "supplier_payment", id, number, request.amount());
        return supplierPayment(id);
    }

    @Transactional
    public PaymentSummary allocateSupplierPayment(long id, List<AllocationRequest> allocations) {
        SupplierPayment payment = lockSupplierPayment(id);
        ensureWritablePayment(payment.paymentDate());
        applySupplierAllocations(id, payment.supplierId(), payment.amount(), allocatedForPayment("supplier_payment_allocations", id), allocations);
        audit(currentUserId(), "SUPPLIER_PAYMENT_ALLOCATED", "supplier_payment", id,
            payment.number(), payment.amount());
        return supplierPayment(id);
    }

    @Transactional(readOnly = true)
    public List<PaymentSummary> supplierPayments(LocalDate fromDate, LocalDate toDate, int limit) {
        validateDateRange(fromDate, toDate);
        int bounded = boundedLimit(limit, 1000);
        return repository.query("Q003", this::paymentSummary, millId, fromDate, fromDate, toDate, toDate, bounded);
    }

    @Transactional(readOnly = true)
    public List<DocumentBalance> supplierPayables(long supplierId) {
        requireMaster(supplierId, "SUPPLIER");
        return repository.query("Q004", (rs, row) -> new DocumentBalance(rs.getLong("id"), rs.getString("purchase_number"),
                rs.getDate("purchase_date").toLocalDate(), rs.getBigDecimal("payable_amount"),
                rs.getBigDecimal("outstanding")), millId, supplierId);
    }

    @Transactional
    public PaymentSummary createBrokerPayment(BrokerPaymentRequest request) {
        validateAmount(request.amount(), true);
        LocalDate paymentDate = requireDate(request.paymentDate());
        String mode = paymentMode(request.paymentMode());
        requireMaster(request.brokerId(), "BROKER");
        periodLocks.assertWritable(millId, paymentDate, null);
        long actor = currentUserId();
        String number = documentNumbers.nextNumber(millId, "BPAY", paymentDate);
        repository.update("Q005", millId, number, request.brokerId(), paymentDate, request.amount(), mode,
            clean(request.referenceNumber()), clean(request.remarks()), actor);
        long id = lastInsertId();
        applyBrokerAllocations(id, request.brokerId(), request.amount(), ZERO, request.allocations());
        audit(actor, "BROKER_PAYMENT_POSTED", "broker_payment", id, number, request.amount());
        return brokerPayment(id);
    }

    @Transactional
    public PaymentSummary allocateBrokerPayment(long id, List<AllocationRequest> allocations) {
        BrokerPayment payment = lockBrokerPayment(id);
        ensureWritablePayment(payment.paymentDate());
        applyBrokerAllocations(id, payment.brokerId(), payment.amount(), allocatedForPayment("broker_payment_allocations", id), allocations);
        audit(currentUserId(), "BROKER_PAYMENT_ALLOCATED", "broker_payment", id,
            payment.number(), payment.amount());
        return brokerPayment(id);
    }

    @Transactional(readOnly = true)
    public List<PaymentSummary> brokerPayments(LocalDate fromDate, LocalDate toDate, int limit) {
        validateDateRange(fromDate, toDate);
        int bounded = boundedLimit(limit, 1000);
        return repository.query("Q006", this::paymentSummary, millId, fromDate, fromDate, toDate, toDate, bounded);
    }

    @Transactional(readOnly = true)
    public List<DocumentBalance> brokerPayables(long brokerId) {
        requireMaster(brokerId, "BROKER");
        return repository.query("Q007", (rs, row) -> new DocumentBalance(rs.getLong("id"), rs.getString("purchase_number"),
                rs.getDate("purchase_date").toLocalDate(), rs.getBigDecimal("commission_amount"),
                rs.getBigDecimal("outstanding")), millId, brokerId);
    }

    @Transactional
    public PaymentSummary createCustomerReceipt(CustomerReceiptRequest request) {
        validateAmount(request.amount(), true);
        LocalDate receiptDate = requireDate(request.receiptDate());
        String mode = paymentMode(request.paymentMode());
        requireMaster(request.customerId(), "CUSTOMER");
        periodLocks.assertWritable(millId, receiptDate, null);
        long actor = currentUserId();
        String number = documentNumbers.nextNumber(millId, "RCPT", receiptDate);
        repository.update("Q008", millId, number, request.customerId(), receiptDate, request.amount(), mode,
            clean(request.referenceNumber()), clean(request.remarks()), actor);
        long id = lastInsertId();
        applyCustomerAllocations(id, request.customerId(), request.amount(), ZERO, request.allocations());
        audit(actor, "CUSTOMER_RECEIPT_POSTED", "customer_receipt", id, number, request.amount());
        return customerReceipt(id);
    }

    @Transactional
    public PaymentSummary allocateCustomerReceipt(long id, List<AllocationRequest> allocations) {
        CustomerReceipt receipt = lockCustomerReceipt(id);
        ensureWritablePayment(receipt.receiptDate());
        applyCustomerAllocations(id, receipt.customerId(), receipt.amount(), allocatedForPayment("customer_receipt_allocations", id), allocations);
        audit(currentUserId(), "CUSTOMER_RECEIPT_ALLOCATED", "customer_receipt", id,
            receipt.number(), receipt.amount());
        return customerReceipt(id);
    }

    @Transactional(readOnly = true)
    public List<PaymentSummary> customerReceipts(LocalDate fromDate, LocalDate toDate, int limit) {
        validateDateRange(fromDate, toDate);
        int bounded = boundedLimit(limit, 1000);
        return repository.query("Q009", this::paymentSummary, millId, fromDate, fromDate, toDate, toDate, bounded);
    }

    @Transactional(readOnly = true)
    public List<DocumentBalance> customerReceivables(long customerId) {
        requireMaster(customerId, "CUSTOMER");
        return repository.query("Q010", (rs, row) -> new DocumentBalance(rs.getLong("id"), rs.getString("invoice_number"),
                rs.getDate("invoice_date").toLocalDate(), rs.getBigDecimal("total_amount"),
                rs.getBigDecimal("outstanding")), millId, customerId);
    }

    @Transactional
    public ExpenseSummary createExpense(ExpenseRequest request) {
        validateAmount(request.amount(), true);
        LocalDate expenseDate = requireDate(request.expenseDate());
        String category = expenseCategory(request.category());
        String mode = paymentMode(request.paymentMode());
        if (request.description().isBlank()) throw badRequest("An expense description is required.");
        periodLocks.assertWritable(millId, expenseDate, null);
        long actor = currentUserId();

        if (request.productionBatchId() != null) {
            LocalDate productionDate = lockInProgressBatch(request.productionBatchId());
            periodLocks.assertWritable(millId, productionDate, null);
        }

        String number = documentNumbers.nextNumber(millId, "EXP", expenseDate);
        repository.update("Q011", millId, number, expenseDate, category, request.amount(), mode,
            clean(request.vendor()), request.description().trim(), clean(request.remarks()),
            request.productionBatchId(), actor);
        long id = lastInsertId();
        if (request.productionBatchId() != null) {
            repository.update("Q012", request.productionBatchId(), productionCategory(category),
                request.description().trim(), request.amount(), id);
        }
        audit(actor, "MILL_EXPENSE_POSTED", "mill_expense", id, number, request.amount());
        return expense(id);
    }

    @Transactional(readOnly = true)
    public List<ExpenseSummary> expenses(LocalDate fromDate, LocalDate toDate, int limit) {
        validateDateRange(fromDate, toDate);
        int bounded = boundedLimit(limit, 1000);
        return repository.query("Q013", (rs, row) -> new ExpenseSummary(rs.getLong("id"), rs.getString("expense_number"),
                rs.getDate("expense_date").toLocalDate(), rs.getString("category"), rs.getBigDecimal("amount"),
                rs.getString("payment_mode"), rs.getString("vendor"), rs.getString("description"),
                rs.getString("remarks"), nullableLong(rs, "production_batch_id"), rs.getString("batch_number")),
            millId, fromDate, fromDate, toDate, toDate, bounded);
    }

    @Transactional(readOnly = true)
    public List<OutstandingSummary> supplierOutstanding() {
        return repository.query("Q014", this::outstandingSummary, millId, millId, millId, millId);
    }

    @Transactional(readOnly = true)
    public List<OutstandingSummary> customerOutstanding() {
        return repository.query("Q015", this::outstandingSummary, millId, millId, millId, millId);
    }

    @Transactional(readOnly = true)
    public List<AgeingSummary> supplierAgeing(LocalDate asOf) {
        LocalDate date = asOf == null ? LocalDate.now(businessZone) : asOf;
        return ageing(date, true);
    }

    @Transactional(readOnly = true)
    public List<AgeingSummary> customerAgeing(LocalDate asOf) {
        LocalDate date = asOf == null ? LocalDate.now(businessZone) : asOf;
        return ageing(date, false);
    }

    @Transactional(readOnly = true)
    public List<CashBookEntry> cashBook(LocalDate fromDate, LocalDate toDate, int limit) {
        validateDateRange(fromDate, toDate);
        if (fromDate == null || toDate == null) throw badRequest("Cash book requires both a start and end date.");
        int bounded = boundedLimit(limit, 1000);
        return repository.query("Q016", (rs, row) -> new CashBookEntry(rs.getLong("id"), rs.getDate("entry_date").toLocalDate(),
                rs.getString("entry_type"), rs.getString("reference"), rs.getString("party_name"),
                rs.getString("payment_mode"), rs.getBigDecimal("debit"), rs.getBigDecimal("credit")),
            millId, millId, millId, millId, millId, fromDate, toDate, bounded);
    }

    @Transactional(readOnly = true)
    public GstReport gstReport(LocalDate fromDate, LocalDate toDate, int limit) {
        validateDateRange(fromDate, toDate);
        if (fromDate == null || toDate == null) {
            throw badRequest("GST report requires both a start and end date.");
        }
        int bounded = boundedLimit(limit, 5000);
        GstTotals totals = repository.queryForObject("Q017", (rs, row) -> new GstTotals(rs.getLong("line_count"), rs.getBigDecimal("taxable_amount"),
                rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"), rs.getBigDecimal("igst_amount"),
                rs.getBigDecimal("total_amount")), millId, fromDate, toDate, millId, fromDate, toDate);
        List<GstReportLine> lines = repository.query("Q018", (rs, row) -> new GstReportLine(rs.getString("document_type"), rs.getString("document_number"),
                rs.getString("invoice_number"), rs.getDate("document_date").toLocalDate(),
                rs.getString("customer_name"), rs.getString("customer_gstin"), rs.getString("supply_type"),
                rs.getString("customer_state_code"), rs.getString("hsn_code"), rs.getBigDecimal("quantity_kg"),
                rs.getBigDecimal("tax_rate"),
                rs.getBigDecimal("taxable_amount"), rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"),
                rs.getBigDecimal("igst_amount"), rs.getBigDecimal("total_amount")),
            millId, fromDate, toDate, millId, fromDate, toDate, bounded);
        return new GstReport(fromDate, toDate, totals.lineCount(), totals.taxableAmount(), totals.cgstAmount(),
            totals.sgstAmount(), totals.igstAmount(), totals.totalAmount(), lines);
    }

    private List<AgeingSummary> ageing(LocalDate asOf, boolean suppliers) {
        if (suppliers) {
            return repository.query("Q019", this::ageingSummary, asOf, millId, millId, millId, asOf, millId, millId);
        }
        return repository.query("Q020", this::ageingSummary, asOf, millId, millId, millId, asOf, millId, millId);
    }

    private void applySupplierAllocations(long paymentId, long supplierId, BigDecimal paymentAmount,
                                          BigDecimal alreadyAllocated,
                                          List<AllocationRequest> requests) {
        applyAllocations(paymentAmount, alreadyAllocated, requests, request -> {
            PurchaseBalance purchase = lockPurchase(request.documentId());
            if (purchase.supplierId() != supplierId) throw badRequest("A purchase allocation must belong to this supplier.");
            BigDecimal remaining = FinanceRules.outstanding(purchase.payable(), ZERO, allocatedPurchase(request.documentId()));
            if (request.amount().compareTo(remaining) > 0) throw conflict("The allocation exceeds the purchase outstanding balance.");
            repository.update("Q021",
                paymentId, request.documentId(), request.amount());
        }, "supplier payment");
    }

    private void applyBrokerAllocations(long paymentId, long brokerId, BigDecimal paymentAmount,
                                        BigDecimal alreadyAllocated,
                                        List<AllocationRequest> requests) {
        applyAllocations(paymentAmount, alreadyAllocated, requests, request -> {
            CommissionBalance commission = lockCommission(request.documentId());
            if (commission.brokerId() != brokerId) throw badRequest("A commission allocation must belong to this broker.");
            BigDecimal remaining = FinanceRules.outstanding(commission.amount(), ZERO, allocatedCommission(request.documentId()));
            if (request.amount().compareTo(remaining) > 0) throw conflict("The allocation exceeds the commission payable.");
            repository.update("Q022",
                paymentId, request.documentId(), request.amount());
            BigDecimal paid = allocatedCommission(request.documentId());
            if (paid.compareTo(commission.amount()) >= 0) {
                repository.update("Q023",
                    request.documentId(), millId);
            }
        }, "broker payment");
    }

    private void applyCustomerAllocations(long receiptId, long customerId, BigDecimal receiptAmount,
                                          BigDecimal alreadyAllocated,
                                          List<AllocationRequest> requests) {
        applyAllocations(receiptAmount, alreadyAllocated, requests, request -> {
            InvoiceBalance invoice = lockInvoice(request.documentId());
            if (invoice.customerId() != customerId) throw badRequest("An invoice allocation must belong to this customer.");
            BigDecimal remaining = FinanceRules.outstanding(
                invoice.total(), invoice.returns(), allocatedInvoice(request.documentId()));
            if (request.amount().compareTo(remaining) > 0) throw conflict("The allocation exceeds the invoice outstanding balance.");
            repository.update("Q024",
                receiptId, request.documentId(), request.amount());
        }, "customer receipt");
    }

    private void applyAllocations(BigDecimal paymentAmount, BigDecimal alreadyAllocated,
                                  List<AllocationRequest> requests,
                                  AllocationWriter writer, String documentName) {
        if (requests == null || requests.isEmpty()) return;
        Set<Long> documents = new HashSet<>();
        BigDecimal total = ZERO;
        for (AllocationRequest request : requests) {
            if (request == null || request.documentId() <= 0 || request.amount() == null) {
                throw badRequest("Every allocation requires a valid document and amount.");
            }
            validateAmount(request.amount(), true);
            if (!documents.add(request.documentId())) throw badRequest("A document can only appear once in an allocation request.");
            total = total.add(request.amount());
            if (FinanceRules.allocationExceedsPayment(paymentAmount, alreadyAllocated, total)) {
                throw conflict("Allocations cannot exceed the unallocated " + documentName + " amount.");
            }
            writer.write(request);
        }
    }

    private BigDecimal allocatedForPayment(String table, long paymentId) {
        return switch (table) {
            case "supplier_payment_allocations" -> repository.sumSupplierPaymentAllocations(paymentId);
            case "broker_payment_allocations" -> repository.sumBrokerPaymentAllocations(paymentId);
            case "customer_receipt_allocations" -> repository.sumCustomerReceiptAllocations(paymentId);
            default -> throw new IllegalArgumentException("Unsupported allocation table.");
        };
    }

    private PurchaseBalance lockPurchase(long id) {
        try {
            return repository.queryForObject("Q025", (rs, row) -> new PurchaseBalance(rs.getLong("supplier_id"), rs.getBigDecimal("payable_amount")), id, millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("A completed purchase was not found.");
        }
    }

    private CommissionBalance lockCommission(long id) {
        try {
            return repository.queryForObject("Q026", (rs, row) -> new CommissionBalance(rs.getLong("broker_id"),
                    rs.getBigDecimal("commission_amount")), id, millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("An outstanding broker commission was not found.");
        }
    }

    private InvoiceBalance lockInvoice(long id) {
        try {
            return repository.queryForObject("Q027", (rs, row) -> new InvoiceBalance(rs.getLong("customer_id"),
                    rs.getBigDecimal("total_amount"), rs.getBigDecimal("returned_amount")), id, millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("A posted invoice was not found.");
        }
    }

    private BigDecimal allocatedPurchase(long purchaseId) {
        return repository.sumSupplierAllocationsForPurchase(purchaseId, millId);
    }

    private BigDecimal allocatedCommission(long commissionId) {
        return repository.sumBrokerAllocationsForCommission(commissionId, millId);
    }

    private BigDecimal allocatedInvoice(long invoiceId) {
        return repository.sumCustomerAllocationsForInvoice(invoiceId, millId);
    }

    private LocalDate lockInProgressBatch(long batchId) {
        try {
            var batch = repository.findBatchForUpdate(batchId, millId)
                .orElseThrow(() -> new org.springframework.dao.EmptyResultDataAccessException(1));
            if (!"IN_PROGRESS".equals(batch.getStatus())) {
                throw conflict("Expenses can only be allocated to an in-progress production batch.");
            }
            return batch.getProductionDate();
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("The production batch was not found.");
        }
    }

    private List<MasterOption> masters(String type) {
        return repository.findActiveMasters(millId, type).stream()
            .map(record -> new MasterOption(record.getId(), record.getCode(), record.getName())).toList();
    }

    private void requireMaster(long id, String type) {
        if (repository.countNonDeletedMasters(id, millId, type) != 1) {
            throw badRequest("Choose a valid " + type.toLowerCase(Locale.ROOT) + ".");
        }
    }

    private SupplierPayment lockSupplierPayment(long id) {
        try {
            return repository.queryForObject("Q034", (rs, row) -> new SupplierPayment(rs.getString("payment_number"), rs.getLong("supplier_id"),
                    rs.getDate("payment_date").toLocalDate(), rs.getBigDecimal("amount")), id, millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("The supplier payment was not found.");
        }
    }

    private BrokerPayment lockBrokerPayment(long id) {
        try {
            return repository.queryForObject("Q035", (rs, row) -> new BrokerPayment(rs.getString("payment_number"), rs.getLong("broker_id"),
                    rs.getDate("payment_date").toLocalDate(), rs.getBigDecimal("amount")), id, millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("The broker payment was not found.");
        }
    }

    private CustomerReceipt lockCustomerReceipt(long id) {
        try {
            return repository.queryForObject("Q036", (rs, row) -> new CustomerReceipt(rs.getString("receipt_number"), rs.getLong("customer_id"),
                    rs.getDate("receipt_date").toLocalDate(), rs.getBigDecimal("amount")), id, millId);
        } catch (org.springframework.dao.EmptyResultDataAccessException exception) {
            throw notFound("The customer receipt was not found.");
        }
    }

    private PaymentSummary supplierPayment(long id) {
        return repository.queryForObject("Q037", this::paymentSummary, id, millId);
    }

    private PaymentSummary brokerPayment(long id) {
        return repository.queryForObject("Q038", this::paymentSummary, id, millId);
    }

    private PaymentSummary customerReceipt(long id) {
        return repository.queryForObject("Q039", this::paymentSummary, id, millId);
    }

    private ExpenseSummary expense(long id) {
        return repository.queryForObject("Q040", (rs, row) -> new ExpenseSummary(rs.getLong("id"), rs.getString("expense_number"),
                rs.getDate("expense_date").toLocalDate(), rs.getString("category"), rs.getBigDecimal("amount"),
                rs.getString("payment_mode"), rs.getString("vendor"), rs.getString("description"),
                rs.getString("remarks"), nullableLong(rs, "production_batch_id"), rs.getString("batch_number")),
            id, millId);
    }

    private PaymentSummary paymentSummary(CommercialRow rs, int row) {
        BigDecimal amount = rs.getBigDecimal("amount");
        BigDecimal allocated = rs.getBigDecimal("allocated_amount");
        return new PaymentSummary(rs.getLong("id"), rs.getLong("party_id"), rs.getString("payment_number"), rs.getString("party_name"),
            rs.getDate("payment_date").toLocalDate(), amount, rs.getString("payment_mode"),
            rs.getString("reference_number"), allocated, amount.subtract(allocated).setScale(4, RoundingMode.HALF_UP));
    }

    private OutstandingSummary outstandingSummary(CommercialRow rs, int row) {
        return new OutstandingSummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
            rs.getBigDecimal("balance"));
    }

    private AgeingSummary ageingSummary(CommercialRow rs, int row) {
        return new AgeingSummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
            rs.getBigDecimal("bucket_0_30"), rs.getBigDecimal("bucket_31_60"),
            rs.getBigDecimal("bucket_61_90"), rs.getBigDecimal("bucket_90_plus"));
    }

    private void audit(long actor, String action, String entityType, long entityId, String reference, BigDecimal amount) {
        repository.update("Q041", millId, actor, action, entityType, Long.toString(entityId), reference, amount);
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

    private long lastInsertId() {
        Long id = repository.queryForObject("Q043", Long.class);
        if (id == null) throw new IllegalStateException("The database did not return the new finance record ID.");
        return id;
    }

    private void ensureWritablePayment(LocalDate paymentDate) {
        periodLocks.assertWritable(millId, paymentDate, null);
    }

    private LocalDate requireDate(LocalDate date) {
        if (date == null) throw badRequest("A business date is required.");
        return date;
    }

    private void validateAmount(BigDecimal amount, boolean positive) {
        if (amount == null || amount.signum() < 0 || (positive && amount.signum() == 0)
            || amount.scale() > 4) {
            throw badRequest(positive
                ? "Amount must be positive and have no more than four decimal places."
                : "Amount must be non-negative and have no more than four decimal places.");
        }
    }

    private String paymentMode(String value) {
        String mode = value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
        if (!PAYMENT_MODES.contains(mode)) throw badRequest("Choose a supported payment mode.");
        return mode;
    }

    private String expenseCategory(String value) {
        String category = value == null ? "" : value.trim().toUpperCase(Locale.ROOT).replace(' ', '_');
        if (!EXPENSE_CATEGORIES.contains(category)) throw badRequest("Choose a supported expense category.");
        return category;
    }

    private String productionCategory(String category) {
        return switch (category) {
            case "ELECTRICITY" -> "ELECTRICITY";
            case "LABOUR" -> "LABOUR";
            case "PACKING_MATERIALS" -> "PACKAGING";
            default -> "OTHER";
        };
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw badRequest("The start date must not be after the end date.");
        }
    }

    private int boundedLimit(int limit, int maximum) {
        if (limit < 1 || limit > maximum) throw badRequest("The result limit must be between 1 and " + maximum + ".");
        return limit;
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private Long nullableLong(CommercialRow rs, String column) {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    @FunctionalInterface
    private interface AllocationWriter {
        void write(AllocationRequest request);
    }


}
