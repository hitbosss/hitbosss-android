// Lee el primer número con coma decimal de maestro.copiedText («Peso: 82,4 kg», «27,5 kg») y lo deja en
// output[NOMBRE] (texto, «82,4») y output[NOMBRE + 'Num'] (número). Con SUMAR, le suma esa cantidad antes.
// Entrada: NOMBRE (obligatorio), SUMAR (opcional).
var m = String(maestro.copiedText).replace(/\./g, '').match(/-?\d+(,\d+)?/);
if (!m) throw new Error('No hay un número en: ' + maestro.copiedText);
var n = parseFloat(m[0].replace(',', '.'));
if (typeof SUMAR !== 'undefined' && SUMAR !== '') n = n + parseFloat(String(SUMAR).replace(',', '.'));
n = Math.round(n * 100) / 100;
output[NOMBRE + 'Num'] = n;
output[NOMBRE] = String(n).replace('.', ',');
