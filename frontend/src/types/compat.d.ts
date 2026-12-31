declare module '@mui/icons-material/*' {
  const icon: any;
  export default icon;
}

declare module 'date-fns' {
  export function format(value: Date | number | string, pattern: string): string;
  export function parseISO(value: string): Date;
}
