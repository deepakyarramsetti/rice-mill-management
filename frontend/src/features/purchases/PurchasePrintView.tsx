import type { PurchaseDetail, Weighment } from './purchaseApi';
import { useQuery } from '@tanstack/react-query';
import { fetchMillPrintDetails } from '../admin/millSettingsApi';

type PrintMode = 'receipt' | 'weighment';

export default function PurchasePrintView({ purchase, mode, weighment }: {
  purchase: PurchaseDetail; mode: PrintMode; weighment?: Weighment;
}) {
  const isWeighmentSlip = mode === 'weighment' && weighment !== undefined;
  const mill = useQuery({ queryKey: ['mill', 'print-details'], queryFn: fetchMillPrintDetails });
  const millSettings = mill.data;
  return (
    <article className="purchase-print-view purchase-print-preview" data-purchase-print>
      <header className="purchase-print-header">
        {millSettings?.logoDataUrl && <img src={millSettings.logoDataUrl} alt="" style={{ maxHeight: 48, maxWidth: 120 }} />}
        <strong>{millSettings?.name ?? 'RICE MILL ERP'}</strong>
        {millSettings?.address && <span>{millSettings.address}</span>}
        {millSettings?.gstin && <span>GSTIN: {millSettings.gstin}</span>}
        {millSettings?.phone && <span>Phone: {millSettings.phone}</span>}
        <span>{isWeighmentSlip ? 'WEIGHMENT SLIP' : 'PADDY PURCHASE RECEIPT'}</span>
      </header>
      <PrintRow label="Purchase" value={purchase.purchaseNumber} />
      <PrintRow label="Date" value={purchase.purchaseDate} />
      <PrintRow label="Supplier" value={`${purchase.supplierName} (${purchase.supplierCode})`} />
      {purchase.supplierType && <PrintRow label="Supplier type" value={purchase.supplierType.replaceAll('_', ' ')} />}
      {purchase.brokerName && <PrintRow label="Paddy supplier" value={purchase.supplierName} />}
      {purchase.brokerName && <PrintRow label="Broker" value={purchase.brokerName} />}
      <PrintRow label="Vehicle" value={purchase.vehicleNumber} />
      {purchase.driverName && <PrintRow label="Driver" value={purchase.driverName} />}
      {purchase.driverMobile && <PrintRow label="Driver mobile" value={purchase.driverMobile} />}

      {isWeighmentSlip ? <>
        <hr />
        <PrintRow label="Weighment no." value={weighment.weighmentNumber} />
        <PrintRow label="Reading" value={weighment.weightType} />
        <PrintRow label="Weight" value={formatWeight(weighment.weightKg)} />
        <PrintRow label="Weighed at" value={formatDateTime(weighment.weighedAt)} />
        <PrintRow label="Operator" value={weighment.operatorName} />
        {weighment.remarks && <PrintRow label="Remarks" value={weighment.remarks} />}
        <hr />
        <PrintRow label="Gross" value={formatWeight(purchase.grossWeightKg)} />
        <PrintRow label="Tare" value={formatWeight(purchase.tareWeightKg)} />
        <PrintRow label="Net" value={formatWeight(purchase.netWeightKg)} strong />
      </> : <>
        <hr />
        <strong>Purchase lines</strong>
        {purchase.items.map((item) => <div className="purchase-print-section" key={item.lineNumber}>
          <PrintRow label={`Line ${item.lineNumber}`} value={`${item.varietyName} (${item.varietyCode})`} />
          <PrintRow label="Expected" value={formatWeight(item.expectedQuantityKg)} />
          <PrintRow label="Received" value={formatWeight(item.finalWeightKg)} />
          <PrintRow label="Payable weight" value={formatWeight(item.payableWeightKg)} />
          <PrintRow label="Rate" value={`${formatMoney(item.rate)} / ${item.rateUnit.replaceAll('_', ' ').toLowerCase()}`} />
          <PrintRow label="Line amount" value={formatMoney(item.baseAmount)} />
          {item.deductionAmount != null && item.deductionAmount > 0
            && <PrintRow label="Quality deduction" value={formatMoney(item.deductionAmount)} />}
        </div>)}
        <hr />
        <strong>Weighbridge</strong>
        {purchase.weighments.map((entry) => (
          <div className="purchase-print-section" key={entry.id}>
            <PrintRow label={entry.weighmentNumber} value={`${entry.weightType}: ${formatWeight(entry.weightKg)}`} />
            <PrintRow label="Time / operator" value={`${formatDateTime(entry.weighedAt)} · ${entry.operatorName}`} />
            {entry.remarks && <PrintRow label="Remarks" value={entry.remarks} />}
          </div>
        ))}
        <PrintRow label="Gross" value={formatWeight(purchase.grossWeightKg)} />
        <PrintRow label="Tare" value={formatWeight(purchase.tareWeightKg)} />
        <PrintRow label="Net received" value={formatWeight(purchase.netWeightKg)} strong />
        {purchase.qualityInspection && <>
          <hr />
          <strong>Quality inspection</strong>
          <PrintRow label="Inspector / time" value={`${purchase.qualityInspection.inspectorName} · ${formatDateTime(purchase.qualityInspection.inspectedAt)}`} />
          <PrintRow label="Decision" value={purchase.qualityInspection.decision} />
          <PrintRow label="Moisture" value={`${purchase.qualityInspection.moisturePercent}%`} />
          <PrintRow label="Foreign material" value={`${purchase.qualityInspection.foreignMaterialPercent}%`} />
          <PrintRow label="Damaged grain" value={`${purchase.qualityInspection.damagedGrainPercent}%`} />
          {purchase.qualityInspection.remarks && <PrintRow label="Remarks" value={purchase.qualityInspection.remarks} />}
          <PrintRow label="Matched rules" value={purchase.qualityInspection.matchedRules === '[]' ? 'None' : purchase.qualityInspection.matchedRules} />
        </>}
        {purchase.charges.length > 0 && <>
          <hr />
          <strong>Purchase charges</strong>
          {purchase.charges.map((charge) => <PrintRow key={charge.code} label={`${charge.name} (${charge.borneBy})`} value={formatMoney(charge.amount)} />)}
        </>}
        {purchase.payableAmount !== null && <>
          <hr />
          <PrintRow label="Base amount" value={formatMoney(purchase.baseAmount)} />
          <PrintRow label="Net charges" value={formatMoney(purchase.chargeAmount)} />
          <PrintRow label="Deductions" value={formatMoney(purchase.deductionAmount)} />
          <PrintRow label="SUPPLIER PAYABLE" value={formatMoney(purchase.payableAmount)} strong />
        </>}
        {purchase.brokerCommissionAmount !== null && <>
          <PrintRow label="Broker commission (separate)" value={formatMoney(purchase.brokerCommissionAmount)} strong />
          <PrintRow label="Payable to broker" value={purchase.brokerName ?? 'Broker'} />
        </>}
        {purchase.lots.length > 0 && <>
          <hr />
          <strong>Paddy stock receipt</strong>
          {purchase.lots.map((lot) => <PrintRow key={lot.id} label={`${lot.lotNumber} · ${lot.warehouseName}`} value={formatWeight(lot.receivedQuantityKg)} />)}
        </>}
      </>}
      <footer className="purchase-print-footer">
        <span>Generated from the Rice Mill ERP purchase record.</span>
        <span>Signature: ____________________</span>
      </footer>
    </article>
  );
}

function PrintRow({ label, value, strong = false }: { label: string; value: string; strong?: boolean }) {
  return <div className={strong ? 'purchase-print-row purchase-print-strong' : 'purchase-print-row'}>
    <span>{label}</span><span>{value}</span>
  </div>;
}

function formatWeight(value: number | null): string {
  if (value === null) return '—';
  return `${formatNumber(value, 2)} kg / ${formatNumber(value / 100, 2)} q / ${formatNumber(value / 1000, 3)} t`;
}

function formatMoney(value: number | null): string {
  return value === null ? '—' : new Intl.NumberFormat('en-IN', {
    style: 'currency', currency: 'INR', maximumFractionDigits: 2,
  }).format(value);
}

function formatNumber(value: number, fractionDigits: number): string {
  return new Intl.NumberFormat('en-IN', { maximumFractionDigits: fractionDigits }).format(value);
}

function formatDateTime(value: string): string {
  return new Date(value).toLocaleString('en-IN', { timeZone: 'Asia/Kolkata' });
}
