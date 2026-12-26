/**
 * Recibe los votos de RecLite y los anota en una hoja de Google.
 * Pega este archivo en Extensiones > Apps Script de una hoja de calculo nueva (ver encuestas/LEEME.md).
 */
var MAXIMO = 20000;   // tope de filas, por si alguien intenta llenar la hoja

function doPost(e) {
  var p = (e && e.parameter) || {};
  var id = limpiar(p.id, 80), voto = limpiar(p.voto, 300), texto = limpiar(p.texto, 500);
  var version = limpiar(p.version, 20), equipo = limpiar(p.equipo, 40);
  if (!id || !equipo || (!voto && !texto)) return responder("faltan datos");

  var candado = LockService.getScriptLock();
  candado.waitLock(20000);
  try {
    var libro = SpreadsheetApp.getActiveSpreadsheet();
    var hoja = libro.getSheetByName("Votos");
    if (!hoja) {
      hoja = libro.insertSheet("Votos");
      hoja.appendRow(["Fecha", "Encuesta", "Voto", "Comentario", "Version", "Equipo"]);
      hoja.setFrozenRows(1);
      libro.insertSheet("Resumen").getRange("A1").setFormula(
        "=QUERY(Votos!B:C, \"select B, C, count(B) where B is not null group by B, C label count(B) 'Votos'\", 1)");
    }
    var filas = hoja.getDataRange().getValues();
    if (filas.length > MAXIMO) return responder("lleno");
    for (var i = 1; i < filas.length; i++) {
      // un voto por equipo y encuesta
      if (String(filas[i][1]) === id && String(filas[i][5]) === equipo) return responder("ok");
    }
    hoja.appendRow([new Date(), id, voto, texto, version, equipo]);
    return responder("ok");
  } finally {
    candado.releaseLock();
  }
}

/** Recorta el texto y evita que se ejecute como formula en la hoja. */
function limpiar(v, max) {
  var s = String(v || "").trim().slice(0, max);
  return /^[=+\-@]/.test(s) ? "'" + s : s;
}

function responder(t) {
  return ContentService.createTextOutput(t);
}
