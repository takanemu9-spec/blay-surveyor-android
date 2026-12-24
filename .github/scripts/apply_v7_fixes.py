from pathlib import Path

def replace_once(path, old, new):
    p = Path(path)
    text = p.read_text(encoding="utf-8")
    if text.count(old) != 1:
        raise SystemExit(f"Expected exactly one match in {path}; found {text.count(old)}")
    p.write_text(text.replace(old, new, 1), encoding="utf-8")

tools = "app/src/main/java/com/blay/surveyor/feature/tools/SurveyToolsScreen.kt"
replace_once(
    tools,
    '    var startY by remember { mutableStateOf("9140000") }\n',
    '    var startY by remember { mutableStateOf("9140000") }\n'
    '    var endX by remember { mutableStateOf("500100") }\n'
    '    var endY by remember { mutableStateOf("9140100") }\n'
)
replace_once(
    tools,
    '    fun number(s: String) = s.replace(",", ".").toDouble()\n',
    '    fun number(s: String): Double = s.replace(",", ".").toDouble().also { require(it.isFinite()) { "Angka harus valid dan terbatas" } }\n'
)
old_inverse = (
    '                        OutlinedTextField(backsight,{backsight=it},label={Text("X titik 2 (untuk inversi) / koordinat")},modifier=Modifier.fillMaxWidth())\n'
    '                        Button(onClick={runCatching{val dx=number(backsight)-number(startX);val dy=number(northing)-number(startY);val d=hypot(dx,dy);var a=Math.toDegrees(atan2(dx,dy));if(a<0)a+=360;"Jarak = $' + '{fmt(d)} m\\nAzimuth = $' + '{fmt(a)}°"}.onSuccess{result=it}.onFailure{result="Input tidak valid: $' + '{it.message}"}}){Text("Hitung inversi (X2 dari kolom X titik 2, Y2 dari Northing)")}\n'
)
new_inverse = (
    '                        OutlinedTextField(endX,{endX=it},label={Text("X titik 2")},modifier=Modifier.fillMaxWidth())\n'
    '                        OutlinedTextField(endY,{endY=it},label={Text("Y titik 2")},modifier=Modifier.fillMaxWidth())\n'
    '                        Button(onClick={runCatching{val dx=number(endX)-number(startX);val dy=number(endY)-number(startY);val d=hypot(dx,dy);var a=Math.toDegrees(atan2(dx,dy));if(a<0)a+=360;"Jarak = $' + '{fmt(d)} m\\nAzimuth = $' + '{fmt(a)}°"}.onSuccess{result=it}.onFailure{result="Input tidak valid: $' + '{it.message}"}}){Text("Hitung inversi (X1/Y1 ke X2/Y2)")}\n'
)
replace_once(tools, old_inverse, new_inverse)

reader = "app/src/main/java/com/blay/surveyor/cad/io/DxfAsciiReader.kt"
replace_once(
    reader,
    '        val lines = text.replace("\\r\\n", "\\n").replace(\'\\r\', \'\\n\').lines()\n',
    '        // Drop trailing blank line(s) before validating DXF group-code/value pairs.\n'
    '        val lines = text.replace("\\r\\n", "\\n").replace(\'\\r\', \'\\n\').lines().toMutableList()\n'
    '        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.lastIndex)\n'
)
replace_once(
    reader,
    '        val pairs = lines.chunked(2).mapNotNull { pair ->\n'
    '            val code = pair[0].trim().toIntOrNull() ?: return@mapNotNull null\n'
    '            PairCode(code, pair[1].trim())\n'
    '        }\n',
    '        val pairs = lines.chunked(2).map { pair ->\n'
    '            val code = pair[0].trim().toIntOrNull()\n'
    '                ?: throw IllegalArgumentException("Invalid DXF group code: $' + '{pair[0]}")\n'
    '            PairCode(code, pair[1].trim())\n'
    '        }\n'
)

writer = "app/src/main/java/com/blay/surveyor/cad/io/DxfAsciiWriter.kt"
replace_once(
    writer,
    '        appendLine("70"); appendLine(drawing.layers.size.toString())\n'
    '        drawing.layers.forEach { layer ->\n',
    '        val exportLayers = (drawing.layers + drawing.entities.map { it.layer }\n'
    '            .distinct().filter { name -> drawing.layers.none { it.name == name } }\n'
    '            .map { com.blay.surveyor.cad.model.CadLayer(it) })\n'
    '        appendLine("70"); appendLine(exportLayers.size.toString())\n'
    '        exportLayers.forEach { layer ->\n'
)

build = Path("app/build.gradle.kts")
b = build.read_text(encoding="utf-8")
if 'versionName = "7.0.0"' not in b:
    if b.count('versionCode = 1') != 1 or b.count('versionName = "1.1.0"') != 1:
        raise SystemExit("Unexpected app version metadata; refusing to overwrite")
    b = b.replace('versionCode = 1', 'versionCode = 7', 1)
    b = b.replace('versionName = "1.1.0"', 'versionName = "7.0.0"', 1)
    build.write_text(b, encoding="utf-8")

print("BLAY V7 targeted fixes applied and validated.")
