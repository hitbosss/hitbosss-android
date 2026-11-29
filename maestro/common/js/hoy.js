// La fecha de hoy (del Mac, que va a la par que el móvil) en los dos formatos de la app:
//   output.hoy      = «29 nov 2026»  (listas de registros de Progreso)
//   output.hoyBarra = «29/11/2026»   (Hits pendientes: «Ranking · 29/11/2026»)
var meses = ['ene', 'feb', 'mar', 'abr', 'may', 'jun', 'jul', 'ago', 'sep', 'oct', 'nov', 'dic'];
var d = new Date();
function dos(n) { return (n < 10 ? '0' : '') + n; }
output.hoy = d.getDate() + ' ' + meses[d.getMonth()] + ' ' + d.getFullYear();
output.hoyBarra = dos(d.getDate()) + '/' + dos(d.getMonth() + 1) + '/' + d.getFullYear();
