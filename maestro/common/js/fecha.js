// «29/11/2026» (campo Fecha de una hoja) → output.hoy = «29 nov 2026», como en las listas de registros de Progreso.
// Entrada: maestro.copiedText (copyTextFrom justo antes).
var meses = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
var m = String(maestro.copiedText).match(/(\d{1,2})\/(\d{1,2})\/(\d{4})/);
if (!m) throw new Error('No es una fecha dd/mm/aaaa: ' + maestro.copiedText);
output.hoy = parseInt(m[1], 10) + ' ' + meses[parseInt(m[2], 10) - 1] + ' ' + m[3];
