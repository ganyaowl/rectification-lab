package com.example.rectificationlab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.sin

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RectificationTheme {
                RectificationApp()
            }
        }
    }
}

data class RectificationInput(
    val feed: Double = 100.0,
    val zF: Double = 0.40,
    val xD: Double = 0.95,
    val xB: Double = 0.05,
    val refluxRatio: Double = 2.5,
    val alpha: Double = 2.4,
    val eta: Double = 0.70,
    val condensationHeat: Double = 35000.0,
)

data class RectificationResult(
    val distillate: Double,
    val bottoms: Double,
    val nMin: Double,
    val nReal: Double,
    val refluxFlow: Double,
    val vaporFlow: Double,
    val condenserDuty: Double,
)

object RectificationCalculator {
    fun calculate(input: RectificationInput): RectificationResult {
        val distillate = input.feed * (input.zF - input.xB) / (input.xD - input.xB)
        val bottoms = input.feed - distillate
        val factor = (input.xD / (1 - input.xD)) * ((1 - input.xB) / input.xB)
        val nMin = ln(factor) / ln(input.alpha)
        val nReal = nMin / input.eta
        val refluxFlow = input.refluxRatio * distillate
        val vaporFlow = distillate * (input.refluxRatio + 1)
        val condenserDuty = vaporFlow * input.condensationHeat
        return RectificationResult(distillate, bottoms, nMin, nReal, refluxFlow, vaporFlow, condenserDuty)
    }

    fun validate(input: RectificationInput): String? {
        if (input.feed <= 0) return "Расход F должен быть больше нуля."
        if (listOf(input.zF, input.xD, input.xB, input.eta).any { it <= 0 || it >= 1 }) {
            return "zF, xD, xB и eta должны быть в диапазоне от 0 до 1."
        }
        if (input.xD <= input.zF || input.zF <= input.xB) return "Должно выполняться условие xD > zF > xB."
        if (input.alpha <= 1) return "alpha должна быть больше 1."
        if (input.refluxRatio <= 0) return "R должно быть больше нуля."
        return null
    }
}

private enum class Screen(val title: String, val icon: ImageVector) {
    Home("Главная", Icons.Outlined.Home),
    Theory("Теория", Icons.Outlined.School),
    Lab("Лабораторная", Icons.Outlined.Science),
    Calc("Расчёт", Icons.Outlined.Calculate),
    Results("Результаты", Icons.Outlined.Assessment),
    Report("Отчёт", Icons.Outlined.Description),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RectificationApp() {
    var screen by remember { mutableStateOf(Screen.Home) }
    var input by remember { mutableStateOf(RectificationInput()) }
    var result by remember { mutableStateOf(RectificationCalculator.calculate(input)) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Rectification Lab") }) },
        bottomBar = {
            NavigationBar {
                Screen.entries.forEach { item ->
                    NavigationBarItem(
                        selected = screen == item,
                        onClick = { screen = item },
                        icon = { Icon(item.icon, contentDescription = item.title) },
                        label = { Text(item.title) },
                    )
                }
            }
        },
    ) { padding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            color = MaterialTheme.colorScheme.background,
        ) {
            when (screen) {
                Screen.Home -> HomeScreen(onOpen = { screen = it })
                Screen.Theory -> TheoryScreen()
                Screen.Lab -> LaboratoryScreen()
                Screen.Calc -> CalculationScreen(
                    initialInput = input,
                    onCalculated = {
                        input = it
                        result = RectificationCalculator.calculate(it)
                        screen = Screen.Results
                    },
                )
                Screen.Results -> ResultsScreen(input, result)
                Screen.Report -> ReportScreen(input, result)
            }
        }
    }
}

@Composable
private fun HomeScreen(onOpen: (Screen) -> Unit) {
    LabPage {
        Text(
            "Виртуальная лаборатория для расчёта ректификационной колонны",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Spacer(Modifier.height(14.dp))
        ColumnDiagram()
        Spacer(Modifier.height(14.dp))
        HomeButton("Теория", Icons.Outlined.School) { onOpen(Screen.Theory) }
        HomeButton("Лабораторная работа", Icons.Outlined.Science) { onOpen(Screen.Lab) }
        HomeButton("Расчёт", Icons.Outlined.Calculate) { onOpen(Screen.Calc) }
        HomeButton("Отчёт", Icons.Outlined.Description) { onOpen(Screen.Report) }
    }
}

@Composable
private fun TheoryScreen() {
    LabPage {
        SectionTitle("Теория")
        InfoCard(
            "Ректификационная колонна",
            "Аппарат разделяет жидкие смеси за счёт различия температур кипения и летучести компонентов. Пар поднимается вверх, жидкость стекает вниз, а многократный контакт фаз повышает концентрацию лёгкого компонента в верхней части колонны.",
        )
        InfoCard(
            "Где применяется",
            "Нефтепереработка, спиртовое производство, химическая технология, фармацевтика и очистка растворителей.",
        )
        InfoCard(
            "Основные части",
            "Колонна, тарелки или насадка, питательная тарелка, куб/ребойлер, конденсатор, флегма, дистиллят и кубовый остаток.",
        )
        InfoCard(
            "Понятия",
            "Флегмовое число R = L / D. Теоретическая тарелка — идеальная ступень равновесного контакта пара и жидкости. Относительная летучесть alpha показывает, насколько легче компонент переходит в пар.",
        )
    }
}

@Composable
private fun LaboratoryScreen() {
    LabPage {
        SectionTitle("Лабораторная работа N1")
        InfoCard("Тема", "Исследование работы ректификационной колонны.")
        InfoCard(
            "Цель",
            "Изучить влияние флегмового числа на качество разделения бинарной смеси и требуемое число тарелок.",
        )
        InfoCard("Исходные данные", "F = 100 кмоль/ч, zF = 0.40, xD = 0.95, xB = 0.05, alpha = 2.4, eta = 0.70.")
        InfoCard(
            "Ход работы",
            "1. Ввести исходные данные.\n2. Рассчитать D и B.\n3. Изменить R от 1.2 до 5.0.\n4. Построить таблицу зависимости числа тарелок от R.\n5. Сделать вывод.",
        )
        ResultTable(
            rows = listOf(
                listOf("R", "D", "B", "N теор.", "N реал."),
                listOf("1.2", "38.89", "61.11", "18", "26"),
                listOf("2.0", "38.89", "61.11", "14", "20"),
                listOf("3.0", "38.89", "61.11", "12", "18"),
                listOf("4.0", "38.89", "61.11", "11", "16"),
            ),
        )
    }
}

@Composable
private fun CalculationScreen(
    initialInput: RectificationInput,
    onCalculated: (RectificationInput) -> Unit,
) {
    var feed by remember { mutableStateOf(initialInput.feed.toString()) }
    var zF by remember { mutableStateOf(initialInput.zF.toString()) }
    var xD by remember { mutableStateOf(initialInput.xD.toString()) }
    var xB by remember { mutableStateOf(initialInput.xB.toString()) }
    var refluxRatio by remember { mutableStateOf(initialInput.refluxRatio.toString()) }
    var alpha by remember { mutableStateOf(initialInput.alpha.toString()) }
    var eta by remember { mutableStateOf(initialInput.eta.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    fun parse(value: String) = value.replace(',', '.').toDoubleOrNull()

    LabPage {
        SectionTitle("Параметры смеси")
        InputField("F - расход исходной смеси, кмоль/ч", feed) { feed = it }
        InputField("zF - концентрация в сырье", zF) { zF = it }
        InputField("xD - концентрация в дистилляте", xD) { xD = it }
        InputField("xB - концентрация в кубовом остатке", xB) { xB = it }
        InputField("R - флегмовое число", refluxRatio) { refluxRatio = it }
        InputField("alpha - относительная летучесть", alpha) { alpha = it }
        InputField("eta - КПД тарелок", eta) { eta = it }
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
        }
        TextButton(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                val values = listOf(parse(feed), parse(zF), parse(xD), parse(xB), parse(refluxRatio), parse(alpha), parse(eta))
                if (values.any { it == null }) {
                    error = "Проверьте числовые значения."
                    return@TextButton
                }
                val next = RectificationInput(
                    feed = values[0]!!,
                    zF = values[1]!!,
                    xD = values[2]!!,
                    xB = values[3]!!,
                    refluxRatio = values[4]!!,
                    alpha = values[5]!!,
                    eta = values[6]!!,
                )
                error = RectificationCalculator.validate(next)
                if (error == null) onCalculated(next)
            },
        ) {
            Icon(Icons.Outlined.Calculate, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Рассчитать")
        }
    }
}

@Composable
private fun ResultsScreen(input: RectificationInput, result: RectificationResult) {
    LabPage {
        SectionTitle("Результаты расчёта")
        Metric("D", result.distillate, "кмоль/ч")
        Metric("B", result.bottoms, "кмоль/ч")
        Metric("Nmin", result.nMin, "тар.")
        Metric("Nreal", result.nReal, "тар.")
        Metric("L", result.refluxFlow, "кмоль/ч")
        Metric("V", result.vaporFlow, "кмоль/ч")
        Metric("Qc", result.condenserDuty / 1000, "МДж/ч")
        InfoCard(
            "Исходные данные",
            "F=${input.feed.fmt()}, zF=${input.zF.fmt()}, xD=${input.xD.fmt()}, xB=${input.xB.fmt()}, R=${input.refluxRatio.fmt()}, alpha=${input.alpha.fmt()}, eta=${input.eta.fmt()}",
        )
        ConcentrationChart(ceil(result.nReal).toInt(), input.xB, input.xD)
    }
}

@Composable
private fun ReportScreen(input: RectificationInput, result: RectificationResult) {
    LabPage {
        SectionTitle("Отчёт")
        InfoCard(
            "Лабораторная работа N1",
            """
            Тема: Исследование работы ректификационной колонны

            Цель: изучить материальный баланс бинарной смеси и оценить параметры разделения.

            Исходные данные:
            F = ${input.feed.fmt()} кмоль/ч
            zF = ${input.zF.fmt()}
            xD = ${input.xD.fmt()}
            xB = ${input.xB.fmt()}
            R = ${input.refluxRatio.fmt()}
            alpha = ${input.alpha.fmt()}
            eta = ${input.eta.fmt()}

            Формулы:
            D = F * (zF - xB) / (xD - xB)
            B = F - D
            Nmin = log((xD / (1 - xD)) * ((1 - xB) / xB)) / log(alpha)
            Nreal = Nmin / eta
            L = R * D
            V = D * (R + 1)
            Qc = V * r

            Результаты:
            D = ${result.distillate.fmt()} кмоль/ч
            B = ${result.bottoms.fmt()} кмоль/ч
            Nmin = ${result.nMin.fmt()}
            Nreal = ${result.nReal.fmt()}
            L = ${result.refluxFlow.fmt()} кмоль/ч
            V = ${result.vaporFlow.fmt()} кмоль/ч
            Qc = ${result.condenserDuty.fmt()} кДж/ч

            Вывод: увеличение флегмового числа обычно улучшает разделение, но повышает энергетическую нагрузку.
            """.trimIndent(),
        )
    }
}

@Composable
private fun LabPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F7FA))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Color(0xFF17324D))
}

@Composable
private fun InfoCard(title: String, text: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun HomeButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        TextButton(modifier = Modifier.fillMaxWidth().padding(6.dp), onClick = onClick) {
            Icon(icon, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(text)
        }
    }
}

@Composable
private fun InputField(label: String, value: String, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        modifier = Modifier.fillMaxWidth(),
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
    )
}

@Composable
private fun Metric(title: String, value: Double, unit: String) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(unit, style = MaterialTheme.typography.bodySmall, color = Color(0xFF5E6B78))
            }
            Text(value.fmt(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun ResultTable(rows: List<List<String>>) {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { index, row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { cell ->
                        Text(
                            cell,
                            modifier = Modifier.weight(1f),
                            fontWeight = if (index == 0) FontWeight.Bold else FontWeight.Normal,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ColumnDiagram() {
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Box(Modifier.fillMaxWidth().height(280.dp).padding(16.dp)) {
            Canvas(Modifier.fillMaxSize()) {
                val columnLeft = size.width * 0.38f
                val columnRight = size.width * 0.62f
                val columnTop = size.height * 0.08f
                val columnBottom = size.height * 0.88f
                val primary = Color(0xFF1464A5)
                val secondary = Color(0xFF2FA7C9)
                drawRoundRect(
                    color = Color(0xFFEAF6FB),
                    topLeft = Offset(columnLeft, columnTop),
                    size = androidx.compose.ui.geometry.Size(columnRight - columnLeft, columnBottom - columnTop),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(42f, 42f),
                )
                drawRoundRect(
                    color = primary,
                    topLeft = Offset(columnLeft, columnTop),
                    size = androidx.compose.ui.geometry.Size(columnRight - columnLeft, columnBottom - columnTop),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(42f, 42f),
                    style = Stroke(width = 4f),
                )
                repeat(7) { index ->
                    val y = columnTop + (index + 1) * (columnBottom - columnTop) / 8
                    drawLine(secondary, Offset(columnLeft + 20, y), Offset(columnRight - 20, y), strokeWidth = 3f, cap = StrokeCap.Round)
                }
                drawArrow(Offset(0f, size.height * 0.48f), Offset(columnLeft, size.height * 0.48f), primary)
                drawArrow(Offset(columnRight, columnTop + 32), Offset(size.width, columnTop + 32), primary)
                drawArrow(Offset(columnRight, columnBottom - 32), Offset(size.width, columnBottom - 32), primary)
            }
            Text("Сырьё F", Modifier.align(Alignment.CenterStart), color = Color(0xFF17324D))
            Text("Дистиллят D", Modifier.align(Alignment.TopEnd), color = Color(0xFF17324D))
            Text("Кубовый остаток B", Modifier.align(Alignment.BottomEnd), color = Color(0xFF17324D))
        }
    }
}

@Composable
private fun ConcentrationChart(platesRaw: Int, xBottom: Double, xDistillate: Double) {
    val plates = max(2, platesRaw)
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(8.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("График концентрации по тарелкам", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(12.dp))
            Canvas(Modifier.fillMaxWidth().height(220.dp)) {
                val plot = Rect(46f, 16f, size.width - 12f, size.height - 34f)
                val primary = Color(0xFF1464A5)
                repeat(5) { i ->
                    val y = plot.top + plot.height * i / 4
                    drawLine(Color(0xFFE1E7EF), Offset(plot.left, y), Offset(plot.right, y), strokeWidth = 1f)
                }
                drawLine(Color(0xFF6B7C8F), plot.bottomLeft, plot.bottomRight, strokeWidth = 2f)
                drawLine(Color(0xFF6B7C8F), plot.bottomLeft, plot.topLeft, strokeWidth = 2f)
                val path = Path()
                repeat(plates) { index ->
                    val t = index.toFloat() / (plates - 1).toFloat()
                    val value = (xBottom + (xDistillate - xBottom) * t).toFloat()
                    val x = plot.left + plot.width * t
                    val y = plot.bottom - plot.height * value
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, primary, style = Stroke(width = 4f, cap = StrokeCap.Round))
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawArrow(start: Offset, end: Offset, color: Color) {
    drawLine(color, start, end, strokeWidth = 4f, cap = StrokeCap.Round)
    val angle = kotlin.math.atan2((end.y - start.y).toDouble(), (end.x - start.x).toDouble())
    val arrow = 14.0
    val path = Path().apply {
        moveTo(end.x, end.y)
        lineTo((end.x - arrow * cos(angle - Math.PI / 6)).toFloat(), (end.y - arrow * sin(angle - Math.PI / 6)).toFloat())
        lineTo((end.x - arrow * cos(angle + Math.PI / 6)).toFloat(), (end.y - arrow * sin(angle + Math.PI / 6)).toFloat())
        close()
    }
    drawPath(path, color)
}

private fun Double.fmt(): String = "%.2f".format(this)

@Composable
private fun RectificationTheme(content: @Composable () -> Unit) {
    val colors: ColorScheme = lightColorScheme(
        primary = Color(0xFF1464A5),
        secondary = Color(0xFF2FA7C9),
        background = Color(0xFFF5F7FA),
        surface = Color.White,
    )
    MaterialTheme(colorScheme = colors, content = content)
}
