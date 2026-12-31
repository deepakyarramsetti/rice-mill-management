import { useParams } from 'react-router-dom';
import { Alert, Box, Button, CircularProgress, Stack, Table, TableBody, TableCell, TableHead, TableRow, Typography } from '@mui/material';
import { useQuery } from '@tanstack/react-query';
import { loadSalesInvoice } from './salesApi';

const money = (value: number) => new Intl.NumberFormat('en-IN', {
  style: 'currency', currency: 'INR', minimumFractionDigits: 2,
}).format(value);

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
  return (
    <Box sx={{ maxWidth: 1000, mx: 'auto', p: { xs: 2, md: 5 }, bgcolor: 'white', '@media print': { p: 0 } }}>
      <Stack direction="row" justifyContent="space-between" alignItems="center" mb={3} sx={{ '@media print': { display: 'none' } }}>
        <Typography variant="h5">Invoice preview</Typography>
        <Button variant="contained" onClick={() => window.print()}>Print invoice</Button>
      </Stack>
      <Typography variant="h4" fontWeight={750} mb={1}>TAX INVOICE</Typography>
      <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" mb={3}>
        <Box><Typography variant="h6">Rice Mill ERP</Typography><Typography>GST State code: {data.millStateCode}</Typography></Box>
        <Box><Typography>Invoice: {data.invoiceNumber}</Typography><Typography>Date: {data.invoiceDate}</Typography>
          <Typography>Dispatch: {data.dispatchNumber}</Typography><Typography>Vehicle: {data.vehicleNumber}</Typography></Box>
      </Stack>
      <Box mb={2}><Typography fontWeight={700}>Bill to: {data.customerName}</Typography>
        <Typography>GSTIN: {data.customerGstin ?? 'Unregistered'} · State code: {data.customerStateCode}</Typography></Box>
      {data.ewayBillNumber && <Typography mb={2}>E-way bill: {data.ewayBillNumber}</Typography>}
      <Table size="small"><TableHead><TableRow>
        <TableCell>Product</TableCell><TableCell>HSN</TableCell><TableCell align="right">Qty kg</TableCell>
        <TableCell align="right">Rate</TableCell><TableCell align="right">Taxable</TableCell>
        <TableCell align="right">Tax</TableCell><TableCell align="right">Amount</TableCell>
      </TableRow></TableHead><TableBody>
        {data.lines.map((line) => <TableRow key={line.id}>
          <TableCell>{line.productName}</TableCell><TableCell>{line.hsnCode}</TableCell>
          <TableCell align="right">{line.quantityKg.toLocaleString('en-IN')}</TableCell>
          <TableCell align="right">{money(line.ratePerKg)}</TableCell>
          <TableCell align="right">{money(line.taxableAmount)}</TableCell>
          <TableCell align="right">{money(line.cgstAmount + line.sgstAmount + line.igstAmount)}</TableCell>
          <TableCell align="right">{money(line.lineTotal)}</TableCell>
        </TableRow>)}
      </TableBody></Table>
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
      <Typography variant="caption" display="block" mt={4}>Operational tax invoice data. Verify statutory requirements before filing.</Typography>
      <style>{'@media print { body { background: white; } @page { margin: 16mm; } }'}</style>
    </Box>
  );
}
