export type MasterType =
  | 'SUPPLIER' | 'BROKER' | 'CUSTOMER' | 'PRODUCT' | 'PACKAGING' | 'WAREHOUSE'
  | 'VEHICLE' | 'MACHINE' | 'VARIETY' | 'GRADE' | 'CHARGE_TYPE' | 'DEDUCTION_RULE'
  | 'EXPENSE_CATEGORY' | 'PAYMENT_MODE' | 'UNIT_CONVERSION' | 'MILLING_CONFIGURATION' | 'TAX_RULE';

export interface MasterField {
  key: string;
  label: string;
  type?: 'text' | 'number' | 'date' | 'select' | 'multiline' | 'weights';
  options?: string[];
  help?: string;
}

export interface MasterDefinition {
  type: MasterType;
  label: string;
  filterField?: string;
  fields: MasterField[];
}

const field = (key: string, label: string, options?: string[], type?: MasterField['type'], help?: string): MasterField => ({
  key, label, ...(options ? { options, type: 'select' as const } : {}), ...(type ? { type } : {}), ...(help ? { help } : {}),
});

export const masterDefinitions: MasterDefinition[] = [
  { type: 'SUPPLIER', label: 'Suppliers', filterField: 'supplierType', fields: [
    field('supplierType', 'Supplier type', ['FARMER', 'BROKER', 'PADDY_SUPPLIER', 'OTHER']),
    field('mobile', 'Mobile number'), field('address', 'Address', undefined, 'multiline'), field('village', 'Village'),
    field('mandal', 'Mandal'), field('district', 'District'), field('state', 'State'), field('gstNumber', 'GSTIN'),
    field('bankName', 'Bank name'), field('bankAccountNumber', 'Bank account number'), field('ifsc', 'IFSC code'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'BROKER', label: 'Brokers', filterField: 'commissionBasis', fields: [
    field('mobile', 'Mobile number'), field('address', 'Address', undefined, 'multiline'),
    field('commissionBasis', 'Commission basis', ['PER_QUINTAL', 'PER_KG', 'PERCENTAGE']),
    field('commissionRate', 'Agreed commission rate', undefined, 'number',
      'Per-broker override. The paddy price is payable to the selected supplier; commission is separate.'),
    field('defaultCommissionRate', 'Default commission rate', undefined, 'number',
      'Used when no agreed per-broker override is set.'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'CUSTOMER', label: 'Customers', filterField: 'customerType', fields: [
    field('customerType', 'Customer type', ['RETAILER', 'WHOLESALER', 'DISTRIBUTOR', 'OTHER']),
    field('mobile', 'Mobile number'), field('address', 'Address', undefined, 'multiline'), field('state', 'State'),
    field('gstNumber', 'GSTIN'), field('creditLimit', 'Credit limit', undefined, 'number'),
    field('paymentTermsDays', 'Payment terms (days)', undefined, 'number'), field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'PRODUCT', label: 'Products', filterField: 'category', fields: [
    field('category', 'Category', ['PADDY', 'RICE', 'BYPRODUCT']),
    field('unit', 'Stock unit', ['KG', 'QUINTAL', 'TON', 'BAG']),
    field('hsnCode', 'HSN code'), field('taxRate', 'Tax rate (%)', undefined, 'number'),
    field('minimumStockKg', 'Minimum stock (kg)', undefined, 'number'),
    field('defaultWarehouseCode', 'Default warehouse code'), field('bagWeightsKg', 'Allowed bag weights (kg)', undefined, 'weights',
      'Comma-separated, configurable weights. Do not assume one bag size.'),
    field('varietyCode', 'Paddy variety code'), field('gradeCode', 'Product grade code'), field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'PACKAGING', label: 'Packaging materials', filterField: 'materialType', fields: [
    field('materialType', 'Material type', ['GUNNY_BAG', 'PP_BAG', 'OTHER']),
    field('bagWeightKg', 'Bag weight (kg)', undefined, 'number'), field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'WAREHOUSE', label: 'Warehouses', filterField: 'warehouseType', fields: [
    field('warehouseType', 'Warehouse type', ['PADDY_GODOWN', 'PADDY_YARD', 'RICE_GODOWN', 'RICE_BAG_STORAGE',
      'HUSK_STORAGE', 'BRAN_STORAGE', 'DISPATCH_AREA', 'PACKAGING_STORE']),
    field('capacityKg', 'Capacity (kg)', undefined, 'number'), field('location', 'Location'), field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'VEHICLE', label: 'Vehicles', filterField: 'ownershipType', fields: [
    field('ownershipType', 'Ownership', ['OWN', 'THIRD_PARTY']), field('vehicleNumber', 'Registration number'),
    field('ownerName', 'Owner name'), field('mobile', 'Mobile number'), field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'MACHINE', label: 'Machines and production lines', fields: [
    field('productionLine', 'Production line'), field('capacityKgPerHour', 'Capacity (kg/hour)', undefined, 'number'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'VARIETY', label: 'Paddy varieties', fields: [
    field('origin', 'Origin'), field('season', 'Season'), field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'GRADE', label: 'Product grades', fields: [
    field('productCode', 'Product code'), field('qualityDescription', 'Quality description', undefined, 'multiline'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'CHARGE_TYPE', label: 'Purchase charge types', fields: [
    field('rateBasis', 'Rate basis', ['FIXED', 'PER_KG', 'PER_QUINTAL', 'PERCENTAGE']),
    field('rate', 'Rate', undefined, 'number'), field('borneBy', 'Charge borne by', ['MILL', 'SUPPLIER', 'CUSTOMER']),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'DEDUCTION_RULE', label: 'Bag and gunny deduction rules', fields: [
    field('deductionType', 'Deduction type', ['BAG', 'GUNNY', 'QUALITY', 'OTHER']),
    field('calculationBasis', 'Calculation basis', ['FIXED', 'PER_BAG', 'PER_KG', 'PERCENTAGE']),
    field('value', 'Configured value', undefined, 'number'), field('unit', 'Unit'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'EXPENSE_CATEGORY', label: 'Expense categories', fields: [field('remarks', 'Remarks', undefined, 'multiline')] },
  { type: 'PAYMENT_MODE', label: 'Payment modes', fields: [field('remarks', 'Remarks', undefined, 'multiline')] },
  { type: 'UNIT_CONVERSION', label: 'Unit conversions', fields: [
    field('fromUnit', 'From unit', ['KG', 'QUINTAL', 'TON', 'BAG', 'PIECE']),
    field('toUnit', 'To unit', ['KG', 'QUINTAL', 'TON', 'BAG', 'PIECE']),
    field('conversionFactor', 'Conversion factor', undefined, 'number'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'MILLING_CONFIGURATION', label: 'Milling configuration', filterField: 'configurationType', fields: [
    field('configurationType', 'Configuration type', ['PRODUCTION_TOLERANCE', 'PROCESS_STAGE']),
    field('processStage', 'Process stage name'),
    field('sequenceOrder', 'Process-stage order', undefined, 'number'),
    field('tolerancePercent', 'Production tolerance (%)', undefined, 'number'),
    field('toleranceKg', 'Production tolerance (kg)', undefined, 'number'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
  { type: 'TAX_RULE', label: 'Effective-dated product tax rules', fields: [
    field('productCode', 'Product code'),
    field('taxRate', 'Tax rate (%)', undefined, 'number'),
    field('effectiveFrom', 'Effective from', undefined, 'date'),
    field('effectiveTo', 'Effective to', undefined, 'date'),
    field('remarks', 'Remarks', undefined, 'multiline'),
  ] },
];
