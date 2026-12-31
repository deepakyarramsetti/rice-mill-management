import { useEffect, useMemo, useState } from 'react';
import axios from 'axios';
import {
  Alert, Box, Button, Card, CardContent, Chip, CircularProgress, MenuItem, Stack, Table, TableBody,
  TableCell, TableHead, TableRow, TextField, Typography,
} from '@mui/material';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { usePermission } from '../auth/authStore';
import {
  cancelProductionBatch, completeProductionBatch, createProductionBatch, loadProductionBatch,
  loadProductionBatches, loadProductionLookups, loadProductionReport, saveProductionExpenses, saveProductionOutputs,
  type ProductionExpense, type ProductionOutput,
} from './productionApi';

const today = new Date().toISOString().slice(0, 10);
const emptyOutput = (): ProductionOutput => ({
  category: 'RICE', productId: 0, quantityKg: 0, gradeId: null, bagCount: 0,
  packagingId: null, packagingPieces: 0, nrvPerKg: null,
});
const emptyExpense = (): ProductionExpense => ({ category: 'ELECTRICITY', description: '', amount: 0 });

function getErrorMessage(error: unknown): string {
  if (axios.isAxiosError<{ message?: string }>(error)) {
    return error.response?.data?.message ?? error.message;
  }
  return error instanceof Error ? error.message : 'The production request failed.';
}

export default function ProductionPage() {
  const queryClient = useQueryClient();
  const canCreate = usePermission('PRODUCTION_CREATE');
  const canComplete = usePermission('PRODUCTION_COMPLETE');
  const canViewReport = usePermission('PRODUCTION_REPORT_VIEW');
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [productionDate, setProductionDate] = useState(today);
  const [lotId, setLotId] = useState('');
  const [inputWarehouseId, setInputWarehouseId] = useState('');
  const [outputWarehouseId, setOutputWarehouseId] = useState('');
  const [inputKg, setInputKg] = useState('');
  const [productionLine, setProductionLine] = useState('');
  const [machineId, setMachineId] = useState('');
  const [operatorName, setOperatorName] = useState('');
  const [remarks, setRemarks] = useState('');
  const [outputs, setOutputs] = useState<ProductionOutput[]>([emptyOutput()]);
  const [expenses, setExpenses] = useState<ProductionExpense[]>([]);
  const [processLossKg, setProcessLossKg] = useState('0');
  const [allocationMethod, setAllocationMethod] = useState<'WEIGHT' | 'NRV'>('WEIGHT');
  const [reviewReason, setReviewReason] = useState('');
  const [cancelReason, setCancelReason] = useState('');
  const batches = useQuery({ queryKey: ['production', 'batches'], queryFn: loadProductionBatches });
  const report = useQuery({
    queryKey: ['production', 'reports'],
    queryFn: loadProductionReport,
    enabled: canViewReport,
  });
  const lookups = useQuery({ queryKey: ['production', 'lookups'], queryFn: loadProductionLookups });
  const detail = useQuery({
    queryKey: ['production', 'batch', selectedId],
    queryFn: () => loadProductionBatch(selectedId!),
    enabled: selectedId !== null,
  });
  useEffect(() => {
    if (!detail.data) return;
    setOutputs(detail.data.outputs.map((output) => ({
      category: output.category,
      productId: output.productId,
      quantityKg: output.quantityKg,
      gradeId: output.gradeId,
      bagCount: output.bagCount,
      packagingId: output.bagTypeId ?? null,
      packagingPieces: output.packagingPieces,
      nrvPerKg: output.nrvPerKg,
    })));
    setExpenses(detail.data.expenses.map(({ category, description, amount }) => ({ category, description, amount })));
    setProcessLossKg(String(detail.data.processLossKg ?? 0));
    setReviewReason(detail.data.toleranceReviewReason ?? '');
  }, [detail.data]);
  const invalidate = async (id?: number) => {
    await Promise.all([
      queryClient.invalidateQueries({ queryKey: ['production', 'batches'] }),
      queryClient.invalidateQueries({ queryKey: ['production', 'lookups'] }),
      queryClient.invalidateQueries({ queryKey: ['production', 'reports'] }),
      ...(id ? [queryClient.invalidateQueries({ queryKey: ['production', 'batch', id] })] : []),
    ]);
  };
  const createMutation = useMutation({
    mutationFn: createProductionBatch,
    onSuccess: async (created) => {
      setSelectedId(created.id);
      setLotId('');
      setInputWarehouseId('');
      setOutputWarehouseId('');
      setInputKg('');
      setOperatorName('');
      await invalidate(created.id);
    },
  });
  const outputsMutation = useMutation({
    mutationFn: (id: number) => saveProductionOutputs(id, outputs),
    onSuccess: async (saved) => invalidate(saved.id),
  });
  const expensesMutation = useMutation({
    mutationFn: (id: number) => saveProductionExpenses(id, expenses),
    onSuccess: async (saved) => invalidate(saved.id),
  });
  const completeMutation = useMutation({
    mutationFn: (id: number) => completeProductionBatch(id, {
      processLossKg: Number(processLossKg), costAllocationMethod: allocationMethod,
      toleranceReviewReason: reviewReason,
    }),
    onSuccess: async (saved) => invalidate(saved.id),
  });
  const cancelMutation = useMutation({
    mutationFn: (id: number) => cancelProductionBatch(id, cancelReason),
    onSuccess: async (saved) => invalidate(saved.id),
  });
  const selectedLot = useMemo(
    () => lookups.data?.paddyLots.find((lot) => String(lot.id) === lotId),
    [lookups.data?.paddyLots, lotId],
  );
  const anyError = createMutation.isError || outputsMutation.isError || expensesMutation.isError
    || completeMutation.isError || cancelMutation.isError || batches.isError || lookups.isError || detail.isError || report.isError;
  const activeError = createMutation.error ?? outputsMutation.error ?? expensesMutation.error
    ?? completeMutation.error ?? cancelMutation.error ?? batches.error ?? lookups.error ?? detail.error ?? report.error;
  const saving = createMutation.isPending || outputsMutation.isPending || expensesMutation.isPending
    || completeMutation.isPending || cancelMutation.isPending;
  const previewOutputTotal = outputs.reduce((sum, output) => sum + (Number(output.quantityKg) || 0), 0);
  const previewDifference = detail.data
    ? detail.data.paddyInputKg - previewOutputTotal - (Number(processLossKg) || 0)
    : 0;

  const updateOutput = (index: number, patch: Partial<ProductionOutput>) => {
    setOutputs((current) => current.map((output, position) => position === index ? { ...output, ...patch } : output));
  };

  return (
    <Stack spacing={3} sx={{ pt: 3 }}>
      <Box>
        <Typography variant="h1">Production</Typography>
        <Typography color="text.secondary" sx={{ mt: 0.75 }}>
          Issue paddy to a batch, enter measured outputs, review mass balance, and post finished stock.
        </Typography>
      </Box>
      {anyError && <Alert severity="error">{getErrorMessage(activeError)}</Alert>}
      {(batches.isLoading || lookups.isLoading) && <CircularProgress aria-label="Loading production data" />}

      {canCreate && lookups.data && (
        <Card>
          <CardContent>
            <Typography variant="h3" sx={{ mb: 2 }}>Start production batch</Typography>
            <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} useFlexGap flexWrap="wrap">
              <TextField label="Production date" type="date" value={productionDate} onChange={(event) => setProductionDate(event.target.value)} InputLabelProps={{ shrink: true }} />
              <TextField select label="Paddy lot" value={lotId} onChange={(event) => {
                const nextId = event.target.value;
                setLotId(nextId);
                const lot = lookups.data.paddyLots.find((item) => String(item.id) === nextId);
                setInputWarehouseId(lot ? String(lot.warehouseId) : '');
              }} sx={{ minWidth: 250 }}>
                {lookups.data.paddyLots.map((lot) => (
                  <MenuItem key={lot.id} value={lot.id}>
                    {lot.lotNumber} · {lot.varietyName} · {lot.availableKg} kg
                  </MenuItem>
                ))}
              </TextField>
              <TextField label="Input paddy (kg)" type="number" value={inputKg} onChange={(event) => setInputKg(event.target.value)} inputProps={{ min: 0, step: '0.001' }} />
              <TextField select label="Output warehouse" value={outputWarehouseId} onChange={(event) => setOutputWarehouseId(event.target.value)} sx={{ minWidth: 220 }}>
                {lookups.data.warehouses.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
              </TextField>
              <TextField label="Production line" value={productionLine} onChange={(event) => setProductionLine(event.target.value)} />
              <TextField select label="Machine" value={machineId} onChange={(event) => setMachineId(event.target.value)} sx={{ minWidth: 200 }}>
                <MenuItem value="">Not specified</MenuItem>
                {lookups.data.machines.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
              </TextField>
              <TextField required label="Operator" value={operatorName} onChange={(event) => setOperatorName(event.target.value)} />
              <TextField label="Remarks" value={remarks} onChange={(event) => setRemarks(event.target.value)} sx={{ minWidth: 240 }} />
            </Stack>
            {selectedLot && <Typography variant="caption" color="text.secondary" sx={{ display: 'block', mt: 1 }}>
              Available in {selectedLot.warehouseName}: {selectedLot.availableKg} kg
            </Typography>}
            <Button sx={{ mt: 2 }} variant="contained" disabled={saving || !canCreate || !selectedLot || !inputKg || !outputWarehouseId || !operatorName.trim()}
              onClick={() => createMutation.mutate({
                productionDate, paddyLotId: Number(lotId), inputWarehouseId: Number(inputWarehouseId),
                outputWarehouseId: Number(outputWarehouseId), paddyInputKg: Number(inputKg),
                productionLine, machineId: machineId ? Number(machineId) : null, operatorName, remarks,
              })}>
              Issue paddy and create batch
            </Button>
          </CardContent>
        </Card>
      )}

      <Card>
        <CardContent>
          <Typography variant="h3" sx={{ mb: 2 }}>Production register</Typography>
          {batches.data?.length === 0 && <Typography color="text.secondary">No production batches recorded.</Typography>}
          {batches.data && batches.data.length > 0 && (
            <Box sx={{ overflowX: 'auto' }}>
              <Table size="small">
                <TableHead><TableRow>
                  <TableCell>Batch</TableCell><TableCell>Date</TableCell><TableCell>Lot / variety</TableCell>
                  <TableCell align="right">Input kg</TableCell><TableCell align="right">Output kg</TableCell>
                  <TableCell align="right">Rice yield</TableCell><TableCell align="right">CMR OTR (target / actual)</TableCell>
                  <TableCell align="right">Cost</TableCell><TableCell>Status</TableCell>
                </TableRow></TableHead>
                <TableBody>{batches.data.map((batch) => (
                  <TableRow key={batch.id} hover selected={selectedId === batch.id} onClick={() => setSelectedId(batch.id)} sx={{ cursor: 'pointer' }}>
                    <TableCell>{batch.batchNumber}</TableCell><TableCell>{batch.productionDate}</TableCell>
                    <TableCell>{batch.cmrAgreementId != null ? `CMR ${batch.cmrAgreementId} · ` : ''}{batch.lotNumber} / {batch.varietyName}</TableCell>
                    <TableCell align="right">{batch.paddyInputKg}</TableCell>
                    <TableCell align="right">{batch.totalOutputKg}</TableCell>
                    <TableCell align="right">{batch.riceYieldPercent == null ? '—' : `${batch.riceYieldPercent}%`}</TableCell>
                    <TableCell align="right">{batch.cmrAgreementId == null ? '—'
                      : `${batch.cmrTargetOtrPercent}% / ${batch.cmrActualOtrPercent == null ? 'pending' : `${batch.cmrActualOtrPercent}%`}`}</TableCell>
                    <TableCell align="right">{batch.totalCostAmount}</TableCell>
                    <TableCell><Chip size="small" label={batch.status} color={batch.status === 'COMPLETED' ? 'success' : batch.status === 'CANCELLED' ? 'default' : 'warning'} /></TableCell>
                  </TableRow>
                ))}</TableBody>
              </Table>
            </Box>
          )}
        </CardContent>
      </Card>

      {canViewReport && (
        <Card>
          <CardContent>
            <Typography variant="h3" sx={{ mb: 2 }}>Production summary</Typography>
            {report.data?.length === 0 && <Typography color="text.secondary">No completed batches to report.</Typography>}
            {report.data && report.data.length > 0 && (
              <Box sx={{ overflowX: 'auto' }}>
                <Table size="small">
                  <TableHead><TableRow>
                    <TableCell>Date</TableCell><TableCell>Machine</TableCell><TableCell align="right">Batches</TableCell>
                    <TableCell align="right">Paddy input kg</TableCell><TableCell align="right">Output kg</TableCell>
                    <TableCell align="right">Avg rice yield</TableCell><TableCell align="right">Avg byproduct yield</TableCell>
                    <TableCell align="right">Avg loss</TableCell><TableCell align="right">Batch cost</TableCell>
                  </TableRow></TableHead>
                  <TableBody>{report.data.map((row) => (
                    <TableRow key={`${row.productionDate}-${row.machineName}`}>
                      <TableCell>{row.productionDate}</TableCell><TableCell>{row.machineName}</TableCell>
                      <TableCell align="right">{row.batchCount}</TableCell><TableCell align="right">{row.paddyInputKg}</TableCell>
                      <TableCell align="right">{row.totalOutputKg}</TableCell>
                      <TableCell align="right">{row.averageRiceYieldPercent == null ? '—' : `${row.averageRiceYieldPercent}%`}</TableCell>
                      <TableCell align="right">{row.averageByproductYieldPercent == null ? '—' : `${row.averageByproductYieldPercent}%`}</TableCell>
                      <TableCell align="right">{row.averageProcessLossPercent == null ? '—' : `${row.averageProcessLossPercent}%`}</TableCell>
                      <TableCell align="right">{row.totalBatchCost}</TableCell>
                    </TableRow>
                  ))}</TableBody>
                </Table>
              </Box>
            )}
          </CardContent>
        </Card>
      )}

      {detail.data && (
        <Card>
          <CardContent>
            <Stack direction={{ xs: 'column', sm: 'row' }} justifyContent="space-between" gap={1} sx={{ mb: 2 }}>
              <Box>
                <Typography variant="h3">{detail.data.batchNumber}</Typography>
                <Typography color="text.secondary">{detail.data.varietyName} · {detail.data.operatorName} · {detail.data.status}</Typography>
              </Box>
              <Typography variant="body2">
                Input {detail.data.paddyInputKg} kg · Process loss {detail.data.processLossKg} kg
              </Typography>
            </Stack>
            {detail.data.cmrAgreementId != null && (
              <Alert severity={detail.data.cmrActualOtrPercent != null
                && detail.data.cmrActualOtrPercent < (detail.data.cmrTargetOtrPercent ?? 0) ? 'warning' : 'info'} sx={{ mb: 2 }}>
                Custom milling agreement {detail.data.cmrAgreementId} · target OTR {detail.data.cmrTargetOtrPercent}%.
                {detail.data.cmrActualOtrPercent != null
                  ? ` Actual OTR ${detail.data.cmrActualOtrPercent}%.`
                  : ' Actual OTR is calculated when this batch is completed.'}
                {detail.data.cmrActualOtrPercent != null && detail.data.cmrTargetOtrPercent != null
                  && detail.data.cmrActualOtrPercent < detail.data.cmrTargetOtrPercent
                  ? ` Below target by ${(detail.data.cmrTargetOtrPercent - detail.data.cmrActualOtrPercent).toFixed(4)} percentage points.`
                  : ''}
                {' '}Client-owned paddy and client-entitled output stock remain separate from mill-owned balances.
              </Alert>
            )}

            {detail.data.status === 'IN_PROGRESS' && canCreate && lookups.data && (
              <>
                <Typography variant="h4" sx={{ mt: 2, mb: 1 }}>Measured outputs</Typography>
                <Stack spacing={1.5}>
                  {outputs.map((output, index) => (
                    <Stack key={index} direction={{ xs: 'column', lg: 'row' }} spacing={1.25} useFlexGap flexWrap="wrap">
                      <TextField select label="Output" value={output.category} onChange={(event) => updateOutput(index, { category: event.target.value })} sx={{ minWidth: 160 }}>
                        {['RICE', 'HUSK', 'BRAN', 'BROKEN_RICE', 'OTHER'].map((category) => <MenuItem key={category} value={category}>{category.replaceAll('_', ' ')}</MenuItem>)}
                      </TextField>
                      <TextField select label="Product" value={output.productId || ''} onChange={(event) => updateOutput(index, { productId: Number(event.target.value) })} sx={{ minWidth: 220 }}>
                        {lookups.data.products.map((item) => <MenuItem key={item.id} value={item.id}>{item.code} · {item.name}</MenuItem>)}
                      </TextField>
                      <TextField label="Measured kg" type="number" value={output.quantityKg || ''} onChange={(event) => updateOutput(index, { quantityKg: Number(event.target.value) })} inputProps={{ min: 0, step: '0.001' }} />
                      <TextField select label="Grade" value={output.gradeId ?? ''} onChange={(event) => updateOutput(index, { gradeId: event.target.value ? Number(event.target.value) : null })} sx={{ minWidth: 150 }}>
                        <MenuItem value="">Not specified</MenuItem>
                        {lookups.data.grades.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
                      </TextField>
                      <TextField label="Bag count" type="number" value={output.bagCount || ''} onChange={(event) => updateOutput(index, { bagCount: Number(event.target.value) })} inputProps={{ min: 0, step: 1 }} />
                      <TextField select label="Bag type" value={output.packagingId ?? ''} onChange={(event) => updateOutput(index, { packagingId: event.target.value ? Number(event.target.value) : null })} sx={{ minWidth: 150 }}>
                        <MenuItem value="">None</MenuItem>
                        {lookups.data.packaging.map((item) => <MenuItem key={item.id} value={item.id}>{item.name}</MenuItem>)}
                      </TextField>
                      <TextField label="Packaging pieces" type="number" value={output.packagingPieces || ''} onChange={(event) => updateOutput(index, { packagingPieces: Number(event.target.value) })} inputProps={{ min: 0, step: 1 }} />
                      <TextField label="NRV / kg" type="number" value={output.nrvPerKg ?? ''} onChange={(event) => updateOutput(index, { nrvPerKg: event.target.value === '' ? null : Number(event.target.value) })} inputProps={{ min: 0, step: '0.01' }} />
                      {outputs.length > 1 && <Button color="error" onClick={() => setOutputs((current) => current.filter((_, position) => position !== index))}>Remove</Button>}
                      {output.packagingId != null && (
                        <Typography variant="caption" color="text.secondary" sx={{ alignSelf: 'center' }}>
                          Packaging in {detail.data.outputWarehouseName}: {
                            lookups.data.packagingStock.find((stock) =>
                              stock.packagingId === output.packagingId && stock.warehouseId === detail.data!.outputWarehouseId,
                            )?.pieces ?? 0
                          } pieces
                        </Typography>
                      )}
                    </Stack>
                  ))}
                  <Box><Button onClick={() => setOutputs((current) => [...current, emptyOutput()])}>Add output line</Button></Box>
                  <Button variant="outlined" disabled={saving || outputs.some((output) => !output.productId || output.quantityKg <= 0)}
                    onClick={() => outputsMutation.mutate(detail.data!.id)}>Save measured outputs</Button>
                </Stack>

                <Typography variant="h4" sx={{ mt: 3, mb: 1 }}>Allocated batch expenses</Typography>
                <Stack spacing={1.5}>
                  {expenses.map((expense, index) => (
                    <Stack key={index} direction={{ xs: 'column', sm: 'row' }} spacing={1.25}>
                      <TextField select label="Category" value={expense.category} onChange={(event) => setExpenses((current) => current.map((item, position) => position === index ? { ...item, category: event.target.value } : item))} sx={{ minWidth: 180 }}>
                        {['ELECTRICITY', 'LABOUR', 'PACKAGING', 'OTHER'].map((category) => <MenuItem key={category} value={category}>{category}</MenuItem>)}
                      </TextField>
                      <TextField label="Description" value={expense.description} onChange={(event) => setExpenses((current) => current.map((item, position) => position === index ? { ...item, description: event.target.value } : item))} />
                      <TextField label="Amount" type="number" value={expense.amount || ''} onChange={(event) => setExpenses((current) => current.map((item, position) => position === index ? { ...item, amount: Number(event.target.value) } : item))} inputProps={{ min: 0, step: '0.01' }} />
                      <Button color="error" onClick={() => setExpenses((current) => current.filter((_, position) => position !== index))}>Remove</Button>
                    </Stack>
                  ))}
                  <Box><Button onClick={() => setExpenses((current) => [...current, emptyExpense()])}>Add expense</Button></Box>
                  <Button variant="outlined" disabled={saving || expenses.some((expense) => !expense.description.trim() || expense.amount < 0)}
                    onClick={() => expensesMutation.mutate(detail.data!.id)}>Save expenses</Button>
                </Stack>

                {outputs.length > 0 && (
                  <Alert severity={Math.abs(previewDifference) > detail.data.toleranceKg ? 'warning' : 'info'} sx={{ mt: 2 }}>
                    Current form: {previewOutputTotal} kg measured output · estimated mass balance difference {previewDifference} kg.
                    Configured tolerance is {detail.data.toleranceKg} kg; the latest saved output values will be used at completion.
                  </Alert>
                )}
                {canComplete && (
                  <Stack direction={{ xs: 'column', md: 'row' }} spacing={1.5} sx={{ mt: 2 }}>
                    <TextField label="Process loss (kg)" type="number" value={processLossKg} onChange={(event) => setProcessLossKg(event.target.value)} inputProps={{ min: 0, step: '0.001' }} />
                    <TextField select label="Cost allocation" value={allocationMethod} onChange={(event) => setAllocationMethod(event.target.value as 'WEIGHT' | 'NRV')} sx={{ minWidth: 180 }}>
                      <MenuItem value="WEIGHT">By weight</MenuItem><MenuItem value="NRV">By NRV</MenuItem>
                    </TextField>
                    <TextField label="Review reason (required outside tolerance)" value={reviewReason} onChange={(event) => setReviewReason(event.target.value)} sx={{ minWidth: 280 }} />
                    <Button variant="contained" disabled={saving || detail.data.outputs.length === 0 || Number(processLossKg) < 0}
                      onClick={() => completeMutation.mutate(detail.data!.id)}>Complete batch and post stock</Button>
                  </Stack>
                )}
                <Stack direction={{ xs: 'column', sm: 'row' }} spacing={1} sx={{ mt: 2 }}>
                  <TextField label="Cancellation reason" value={cancelReason} onChange={(event) => setCancelReason(event.target.value)} />
                  <Button color="error" disabled={saving || !cancelReason.trim()} onClick={() => cancelMutation.mutate(detail.data!.id)}>
                    Cancel and restore paddy
                  </Button>
                </Stack>
              </>
            )}

            {detail.data.status !== 'IN_PROGRESS' && (
              <Stack spacing={1}>
                {detail.data.outputs.map((output) => (
                  <Typography key={output.id} variant="body2">
                    {output.category.replaceAll('_', ' ')} — {output.productName}: {output.quantityKg} kg
                    {output.bagCount > 0 ? ` · ${output.bagCount} bags` : ''}
                    {(output.allocatedCost ?? 0) > 0 ? ` · allocated cost ${output.allocatedCost}` : ''}
                  </Typography>
                ))}
                {detail.data.massBalanceDifferenceKg != null && (
                  <Typography variant="body2">
                    Mass balance difference {detail.data.massBalanceDifferenceKg} kg · rice yield {detail.data.riceYieldPercent}% ·
                    byproduct yield {detail.data.byproductYieldPercent}% · process loss {detail.data.processLossPercent}%
                  </Typography>
                )}
                <Typography variant="body2">Batch cost {detail.data.totalCostAmount} · allocation {detail.data.costAllocationMethod}</Typography>
                {detail.data.toleranceReviewReason && <Alert severity="warning">Tolerance review: {detail.data.toleranceReviewReason}</Alert>}
              </Stack>
            )}
          </CardContent>
        </Card>
      )}
    </Stack>
  );
}
