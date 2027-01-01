import { useParams } from 'react-router-dom';
import { Alert, Box, Button, CircularProgress, Divider, Stack, Table, TableBody, TableCell, TableHead, TableRow, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { loadSalesInvoice } from './salesApi';

const money = (value: number) => new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', minimumFractionDigits: 2,
}).format(value);

const percent = (value: number) => `${new Intl.NumberFormat('en-IN', {
  maximumFractionDigits: 2,
}).format(value)}%`;

const gstStates: Record<string, string> = {
  '01': 'Jammu and Kashmir', '02': 'Himachal Pradesh', '03': 'Punjab', '04': 'Chandigarh',
  '05': 'Uttarakhand', '06': 'Haryana', '07': 'Delhi', '08': 'Rajasthan', '09': 'Uttar Pradesh',
  '10': 'Bihar', '11': 'Sikkim', '12': 'Arunachal Pradesh', '13': 'Nagaland', '14': 'Manipur',
  '15': 'Mizoram', '16': 'Tripura', '17': 'Meghalaya', '18': 'Assam', '19': 'West Bengal',
  '20': 'Jharkhand', '21': 'Odisha', '22': 'Chhattisgarh', '23': 'Madhya Pradesh', '24': 'Gujarat',
  '25': 'Daman and Diu', '26': 'Dadra and Nagar Haveli', '27': 'Maharashtra',
  '28': 'Andhra Pradesh', '29': 'Karnataka', '30': 'Goa', '31': 'Lakshadweep', '32': 'Kerala',
  '33': 'Tamil Nadu', '34': 'Puducherry', '35': 'Andaman and Nicobar Islands', '36': 'Telangana',
  '37': 'Andhra Pradesh', '38': 'Ladakh',
};

function stateLabel(name: string | null, code: string | null) {
  const normalizedName = name?.trim();
  const stateName = normalizedName && !/^\d{2}$/.test(normalizedName)
    ? normalizedName : (code ? gstStates[code] : null);
  if (stateName && code) return `${stateName} (${code})`;
  return stateName || (code ? `State code ${code}` : 'Not recorded');
}

function display(value: string | null) {
  return value?.trim() || 'Not recorded';
}

export default function SalesInvoicePrintPage() {
  const { id } = useParams();
  const invoiceId = Number(id);
  const invoice = useQuery({
    queryKey: ['sales', 'invoice', invoiceId],
    queryFn: () => loadSalesInvoice(invoiceId),
    enabled: Number.isInteger(invoiceId) && invoiceId > 0,
  });
  if (!Number.isInteger(invoiceId) || invoiceId <= 0) return <Alert severity="error">Invalid invoice.</Alert>;
  if (invoice.isLoading) return <Box sx={{ display: 'grid', placeItems: 'center', minHeight: 180 }}><CircularProgress /></Box>;
  if (invoice.isError || !invoice.data) return <Alert severity="error">Invoice could not be loaded.</Alert>;
  const data = invoice.data;
  const seller = data.printDetails.seller;
  const buyer = data.printDetails.buyer;
  const isDraft = data.status === 'DRAFT';
  const isCancelled = data.status === 'CANCELLED';
  const isLegacy = data.status === 'POSTED' && !data.printDetails.snapshotAvailable;
  return (
    <Box className="sales-invoice-print" sx={{
      maxWidth: 1000, mx: 'auto', p: { xs: 2, md: 5 }, bgcolor: 'white',
      '@media print': { maxWidth: 'none', p: 0, color: '#111' },
    }}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" mb={3} sx={{ '@media print': { display: 'none' } }}>
        <Typography variant="h5">Invoice preview</Typography>
        <Button variant="contained" onClick={() => window.print()}>Print invoice</Button>
      </Stack>
      {(isDraft || isCancelled) && <Typography
        sx={{ position: 'fixed', inset: 0, display: 'grid', placeItems: 'center', fontSize: 96,
          fontWeight: 900, color: 'rgba(180,40,40,.14)', transform: 'rotate(-30deg)',
          pointerEvents: 'none', zIndex: 0 }}>{isDraft ? 'DRAFT' : 'CANCELLED'}</Typography>}
      <Typography variant="h4" fontWeight={750} mb={1}>
        {isDraft ? 'DRAFT INVOICE' : isCancelled ? 'CANCELLED DISPATCH' : 'TAX INVOICE'}
      </Typography>
      {isDraft && <Typography color="error" fontWeight={700} mb={1}>
        No final invoice number has been allocated.
      </Typography>}
      {isCancelled && <Typography color="error" fontWeight={700} mb={1}>
        This dispatch was cancelled; this document is not a tax invoice.
      </Typography>}
      {isLegacy && <Alert severity="warning" sx={{ mb: 2, '@media print': { py: 0, px: 1 } }}>
        Historical party details were not captured at finalization. Current master and mill details are intentionally not substituted.
      </Alert>}

      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={2} mb={2}>
        <Box sx={{ flex: 1 }}>
          {seller.logoDataUrl && <Box component="img" src={seller.logoDataUrl} alt="Mill logo"
            sx={{ maxWidth: 180, maxHeight: 80, objectFit: 'contain', display: 'block', mb: 1 }} />}
          <Typography variant="h6" fontWeight={700}>{display(seller.name)}</Typography>
          <Typography>{display(seller.address)}</Typography>
          <Typography>GSTIN: {display(seller.gstin)}</Typography>
          <Typography>State: {stateLabel(null, seller.stateCode)}</Typography>
          <Typography>Phone: {display(seller.phone)}</Typography>
        </Box>
        <Box sx={{ minWidth: 220 }}>
          <Typography fontWeight={700}>{isDraft ? 'Draft reference' : 'Invoice number'}: {data.invoiceNumber ?? `DRAFT #${data.id}`}</Typography>
          <Typography>Invoice date: {data.invoiceDate ?? 'Not finalized'}</Typography>
          <Typography>Dispatch number: {data.dispatchNumber}</Typography>
          <Typography>Vehicle number: {data.vehicleNumber}</Typography>
          <Typography>E-way bill: {display(data.ewayBillNumber)}</Typography>
        </Box>
      </Stack>

      <Divider sx={{ my: 1 }} />
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" spacing={2} mb={2}>
        <Box sx={{ flex: 1 }}>
          <Typography fontWeight={700} mb={0.5}>Buyer / Bill to</Typography>
          <Typography>{display(buyer.name)}</Typography>
          <Typography>{display(buyer.address)}</Typography>
          <Typography>GSTIN: {buyer.gstin?.trim() || 'Unregistered'}</Typography>
          <Typography>State: {stateLabel(buyer.stateName, buyer.stateCode)}</Typography>
        </Box>
        <Box sx={{ minWidth: 220 }}>
          <Typography fontWeight={700}>Place of supply</Typography>
          <Typography>{stateLabel(buyer.stateName, buyer.stateCode)}</Typography>
          <Typography>Seller bank: {display(seller.bankName)}</Typography>
          <Typography>A/c: {display(seller.bankAccountNumber)}</Typography>
          <Typography>IFSC: {display(seller.bankIfsc)}</Typography>
        </Box>
      </Stack>

      <Table size="small" sx={{
        tableLayout: 'fixed',
        '& th, & td': { px: 0.5, py: 0.75, overflowWrap: 'anywhere' },
        '& thead': { display: 'table-header-group' },
        '& tr': { breakInside: 'avoid', pageBreakInside: 'avoid' },
      }}>
        <TableHead><TableRow>
          <TableCell sx={{ width: '17%' }}>Description</TableCell>
          <TableCell sx={{ width: '7%' }}>HSN</TableCell>
          <TableCell align="right" sx={{ width: '8%' }}>Qty / unit</TableCell>
          <TableCell align="right" sx={{ width: '9%' }}>Rate</TableCell>
          <TableCell align="right" sx={{ width: '9%' }}>Discount</TableCell>
          <TableCell align="right" sx={{ width: '10%' }}>Taxable</TableCell>
          <TableCell align="right" sx={{ width: '9%' }}>CGST % / amt</TableCell>
          <TableCell align="right" sx={{ width: '9%' }}>SGST % / amt</TableCell>
          <TableCell align="right" sx={{ width: '9%' }}>IGST % / amt</TableCell>
          <TableCell align="right" sx={{ width: '13%' }}>Line total</TableCell>
        </TableRow></TableHead>
        <TableBody>
          {data.lines.map((line) => <TableRow key={line.id}>
            <TableCell>{line.productName}</TableCell>
            <TableCell>{line.hsnCode}</TableCell>
            <TableCell align="right">{line.quantityKg.toLocaleString('en-IN')} kg</TableCell>
            <TableCell align="right">{money(line.ratePerKg)}</TableCell>
            <TableCell align="right">{money(line.discountAmount)}</TableCell>
            <TableCell align="right">{money(line.taxableAmount)}</TableCell>
            <TableCell align="right">{percent(line.cgstRate)} / {money(line.cgstAmount)}</TableCell>
            <TableCell align="right">{percent(line.sgstRate)} / {money(line.sgstAmount)}</TableCell>
            <TableCell align="right">{percent(line.igstRate)} / {money(line.igstAmount)}</TableCell>
            <TableCell align="right">{money(line.lineTotal)}</TableCell>
          </TableRow>)}
        </TableBody>
      </Table>
      <Stack sx={{ maxWidth: 360, ml: 'auto', mt: 2 }} spacing={0.5}>
        <Typography>Subtotal: {money(data.subtotalAmount)}</Typography>
        <Typography>Discount: {money(data.discountAmount)}</Typography>
        <Typography>Taxable amount: {money(data.taxableAmount)}</Typography>
        <Typography>CGST: {money(data.cgstAmount)}</Typography>
        <Typography>SGST: {money(data.sgstAmount)}</Typography>
        <Typography>IGST: {money(data.igstAmount)}</Typography>
        <Typography>Round-off: {money(data.roundOffAmount)}</Typography>
        <Typography variant="h6" fontWeight={750}>Invoice total: {money(data.totalAmount)}</Typography>
      </Stack>
      <Typography fontWeight={600} mt={1}>Amount in words: {data.amountInWords}</Typography>
      <Stack direction="row" justifyContent="flex-end" mt={6} sx={{ breakInside: 'avoid', pageBreakInside: 'avoid' }}>
        <Box sx={{ width: 240, textAlign: 'center' }}>
          <Divider sx={{ mb: 1 }} />
          <Typography>Authorised signatory</Typography>
          <Typography>{display(seller.name)}</Typography>
        </Box>
      </Stack>
      <Typography variant="caption" display="block" mt={3}>
        Statutory particulars, tax classification, place of supply, and tax amounts require CA verification before filing.
      </Typography>
      <style>{`
        @media print {
          body { background: white; }
          @page { size: A4 portrait; margin: 10mm; }
          .sales-invoice-print thead { display: table-header-group; }
          .sales-invoice-print tr { break-inside: avoid; page-break-inside: avoid; }
        }
      `}</style>
    </Box>
  );
}
