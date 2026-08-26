package com.bazrkar.perpwalletapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bazrkar.perpwalletapp.academy.AcademyCatalog
import com.bazrkar.perpwalletapp.academy.AcademyRepository
import com.bazrkar.perpwalletapp.simulator.SimulatorState
import com.bazrkar.perpwalletapp.simulator.SimulatorEngine
import com.bazrkar.perpwalletapp.simulator.TradeSide
import com.bazrkar.perpwalletapp.tools.RiskCalculator
import java.math.BigDecimal
import java.math.RoundingMode

private val AcademyColors = darkColorScheme(
    background = androidx.compose.ui.graphics.Color(0xFF0B0F14),
    surface = androidx.compose.ui.graphics.Color(0xFF111827),
    primary = androidx.compose.ui.graphics.Color(0xFF22C55E),
    onPrimary = androidx.compose.ui.graphics.Color(0xFF07120B),
    onBackground = androidx.compose.ui.graphics.Color(0xFFE5E7EB),
    onSurface = androidx.compose.ui.graphics.Color(0xFFE5E7EB),
    onSurfaceVariant = androidx.compose.ui.graphics.Color(0xFF9CA3AF)
)

private enum class MainTab {
    HOME,
    COURSES,
    SIMULATOR,
    TOOLS,
    PROFILE
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme(colorScheme = AcademyColors) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AcademyApp()
                }
            }
        }
    }
}

@Composable
private fun AcademyApp() {

    val context = androidx.compose.ui.platform.LocalContext.current
    AcademyCatalog.initialize(context)
    val repository = remember { AcademyRepository(context) }

    var currentTab by remember {
        mutableStateOf(MainTab.HOME)
    }

    var refreshKey by remember {
        mutableIntStateOf(0)
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == MainTab.HOME,
                    onClick = { currentTab = MainTab.HOME },
                    icon = {},
                    label = { Text("خانه") }
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.COURSES,
                    onClick = { currentTab = MainTab.COURSES },
                    icon = {},
                    label = { Text("آموزش") }
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.SIMULATOR,
                    onClick = { currentTab = MainTab.SIMULATOR },
                    icon = {},
                    label = { Text("شبیه‌ساز") }
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.TOOLS,
                    onClick = { currentTab = MainTab.TOOLS },
                    icon = {},
                    label = { Text("ابزارها") }
                )

                NavigationBarItem(
                    selected = currentTab == MainTab.PROFILE,
                    onClick = { currentTab = MainTab.PROFILE },
                    icon = {},
                    label = { Text("پروفایل") }
                )
            }
        }
    ) { padding ->

        when (currentTab) {

            MainTab.HOME -> HomeScreen(
                repository = repository,
                refreshKey = refreshKey,
                onOpenCourses = { currentTab = MainTab.COURSES },
                onOpenSimulator = { currentTab = MainTab.SIMULATOR }
            )

            MainTab.COURSES -> CoursesScreen(
                repository = repository,
                onChanged = { refreshKey++ }
            )

            MainTab.SIMULATOR -> SimulatorScreen()

            MainTab.TOOLS -> RiskToolScreen()

            MainTab.PROFILE -> ProfileScreen(
                repository = repository
            )
        }
    }
}

@Composable
private fun HomeScreen(
    repository: AcademyRepository,
    refreshKey: Int,
    onOpenCourses: () -> Unit,
    onOpenSimulator: () -> Unit
) {
    // force recomposition after lesson changes
    refreshKey.hashCode()

    val progress = repository.overallProgress()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {

        item {
            Text(
                text = "BAZR Trading Academy",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Text(
                text = "آموزش ترید، تمرین و شبیه‌سازی؛ مستقل از بک‌اند.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("پیشرفت آموزشی")
                    Text(
                        "${(progress * 100).toInt()}٪",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenCourses
                ) {
                    Text("شروع آموزش")
                }

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = onOpenSimulator
                ) {
                    Text("تمرین ترید")
                }
            }
        }

        item {
            Text(
                "دوره‌های اصلی",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        items(AcademyCatalog.courses.take(4)) { course ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(course.title, fontWeight = FontWeight.SemiBold)
                    Text(
                        course.subtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${repository.completedLessonCount(course.id)} از ${course.lessons} درس تکمیل شده"
                    )
                }
            }
        }
    }
}

@Composable
private fun CoursesScreen(
    repository: AcademyRepository,
    onChanged: () -> Unit
) {
    var selectedCourseId by remember {
        mutableIntStateOf(0)
    }

    var selectedLessonId by remember {
        mutableIntStateOf(0)
    }

    var showAnswer by remember {
        mutableStateOf(false)
    }

    val selectedLesson =
        AcademyCatalog.lessonById(selectedLessonId)

    if (selectedCourseId == 0) {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {

            item {
                Text(
                    "دوره‌های آموزشی",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            item {
                Text(
                    "محتوای آموزشی کاملاً داخل اپلیکیشن قرار دارد و برای مطالعه به سرور نیاز ندارد.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(AcademyCatalog.courses) { course ->

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        selectedCourseId = course.id
                    }
                ) {

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {

                        Text(
                            course.title,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            course.subtitle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            "${repository.completedLessonCount(course.id)} / ${course.lessons} درس"
                        )

                        if (course.premium) {
                            Text(
                                "دوره پیشرفته",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

    } else {

        val course = AcademyCatalog.courses.first {
            it.id == selectedCourseId
        }

        val lessons =
            AcademyCatalog.lessonsForCourse(selectedCourseId)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {

            TextButton(
                onClick = {
                    selectedCourseId = 0
                }
            ) {
                Text("← بازگشت به دوره‌ها")
            }

            Text(
                course.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                items(lessons) { lesson ->

                    val completed =
                        repository.isLessonCompleted(lesson.id)

                    Card(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {

                            Text(
                                lesson.title,
                                fontWeight = FontWeight.SemiBold
                            )

                            Text(
                                "${lesson.minutes} دقیقه مطالعه"
                            )

                            Text(
                                if (lesson.free) {
                                    "رایگان"
                                } else {
                                    "محتوای پیشرفته"
                                },
                                color = if (lesson.free) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {

                                Button(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        selectedLessonId = lesson.id
                                        showAnswer = false
                                    }
                                ) {
                                    Text("مطالعه درس")
                                }

                                Button(
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        repository.setLessonCompleted(
                                            lesson.id,
                                            !completed
                                        )
                                        onChanged()
                                    }
                                ) {
                                    Text(
                                        if (completed) {
                                            "تکمیل شد ✓"
                                        } else {
                                            "تکمیل"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    selectedLesson?.let { lesson ->

        AlertDialog(
            onDismissRequest = {
                selectedLessonId = 0
            },
            title = {
                Text(lesson.title)
            },
            text = {

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {

                    Text(
                        lesson.content
                    )

                    if (lesson.keyPoints.isNotEmpty()) {

                        Text(
                            "نکات کلیدی",
                            fontWeight = FontWeight.Bold
                        )

                        lesson.keyPoints.forEach {
                            Text("• $it")
                        }
                    }

                    if (lesson.quizQuestion.isNotBlank()) {

                        Text(
                            "آزمون کوتاه",
                            fontWeight = FontWeight.Bold
                        )

                        Text(lesson.quizQuestion)

                        if (showAnswer) {
                            Text(
                                "پاسخ: ${lesson.quizAnswer}",
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            },
            confirmButton = {

                if (lesson.quizQuestion.isNotBlank()) {

                    TextButton(
                        onClick = {
                            showAnswer = !showAnswer
                        }
                    ) {
                        Text(
                            if (showAnswer) {
                                "پنهان کردن پاسخ"
                            } else {
                                "نمایش پاسخ"
                            }
                        )
                    }

                } else {

                    TextButton(
                        onClick = {
                            selectedLessonId = 0
                        }
                    ) {
                        Text("بستن")
                    }
                }
            }
        )
    }
}

@Composable
private fun SimulatorScreen() {

    var state by remember {
        mutableStateOf(SimulatorState())
    }

    var marginText by remember {
        mutableStateOf("100")
    }

    var leverageText by remember {
        mutableStateOf("5")
    }

    var stopText by remember {
        mutableStateOf("")
    }

    var targetText by remember {
        mutableStateOf("")
    }

    var priceText by remember {
        mutableStateOf("100000")
    }

    var selectedSide by remember {
        mutableStateOf(TradeSide.LONG)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        item {
            Text(
                "شبیه‌ساز حرفه‌ای ترید",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Text(
                "تمام معاملات در این قسمت مجازی هستند.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {

                    Text(
                        "موجودی",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "${state.walletBalance.setScale(2, RoundingMode.DOWN)}",
                        style = MaterialTheme.typography.headlineMedium
                    )

                    Text(
                        "قیمت BTC: ${state.currentPrice.setScale(2, RoundingMode.DOWN)}"
                    )

                    Text(
                        "Equity: ${state.equity.setScale(2, RoundingMode.DOWN)}"
                    )

                    if (state.position != null) {

                        Text(
                            "موقعیت فعال: ${state.position!!.side}",
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            "PnL: ${state.unrealizedPnl.setScale(2, RoundingMode.DOWN)}"
                        )
                    } else {

                        Text(
                            "موقعیت فعال ندارید.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedSide = TradeSide.LONG
                    }
                ) {
                    Text(
                        if (selectedSide == TradeSide.LONG) {
                            "✓ Long"
                        } else {
                            "Long"
                        }
                    )
                }

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedSide = TradeSide.SHORT
                    }
                ) {
                    Text(
                        if (selectedSide == TradeSide.SHORT) {
                            "✓ Short"
                        } else {
                            "Short"
                        }
                    )
                }
            }
        }

        item {
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("قیمت فعلی BTC") },
                singleLine = true
            )
        }

        item {
            OutlinedTextField(
                value = marginText,
                onValueChange = { marginText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Margin (USDT)") },
                singleLine = true
            )
        }

        item {
            OutlinedTextField(
                value = leverageText,
                onValueChange = { leverageText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Leverage") },
                singleLine = true
            )
        }

        item {
            OutlinedTextField(
                value = stopText,
                onValueChange = { stopText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Stop Loss - اختیاری") },
                singleLine = true
            )
        }

        item {
            OutlinedTextField(
                value = targetText,
                onValueChange = { targetText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Take Profit - اختیاری") },
                singleLine = true
            )
        }

        item {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {

                Button(
                    modifier = Modifier.weight(1f),
                    enabled = state.position == null,
                    onClick = {

                        val price =
                            priceText.toBigDecimalOrNull()
                                ?: return@Button

                        val margin =
                            marginText.toBigDecimalOrNull()
                                ?: return@Button

                        val leverage =
                            leverageText.toIntOrNull()
                                ?: return@Button

                        val sl =
                            stopText.toBigDecimalOrNull()

                        val tp =
                            targetText.toBigDecimalOrNull()

                        state = SimulatorEngine.openMarket(
                            state = state.copy(
                                currentPrice = price
                            ),
                            side = selectedSide,
                            margin = margin,
                            leverage = leverage,
                            stopLoss = sl,
                            takeProfit = tp
                        )
                    }
                ) {
                    Text("باز کردن معامله")
                }

                Button(
                    modifier = Modifier.weight(1f),
                    enabled = state.position != null,
                    onClick = {
                        state = SimulatorEngine.closePosition(
                            state,
                            "Manual close"
                        )
                    }
                ) {
                    Text("بستن معامله")
                }
            }
        }

        item {

            Button(
                modifier = Modifier.fillMaxWidth(),
                onClick = {

                    val price =
                        priceText.toBigDecimalOrNull()
                            ?: return@Button

                    state = SimulatorEngine.updatePrice(
                        state,
                        price
                    )
                }
            ) {
                Text("اعمال قیمت جدید")
            }
        }

        item {

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {

                    Text(
                        "آمار معاملات",
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        "تعداد معاملات: ${state.history.size}"
                    )

                    Text(
                        "Win Rate: ${
                            (SimulatorEngine.winRate(state) * 100)
                                .toBigDecimal()
                                .setScale(1, RoundingMode.DOWN)
                        }٪"
                    )

                    Text(
                        "Realized PnL: ${
                            SimulatorEngine
                                .totalRealizedPnl(state)
                                .setScale(2, RoundingMode.DOWN)
                        } USDT"
                    )

                    Text(
                        "Max Drawdown: ${
                            SimulatorEngine
                                .maxDrawdown(state)
                                .setScale(2, RoundingMode.DOWN)
                        } USDT"
                    )
                }
            }
        }

        item {

            Text(
                "معاملات اخیر",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(state.history.reversed()) { trade ->

            Card(
                modifier = Modifier.fillMaxWidth()
            ) {

                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {

                    Text(
                        "${trade.side} | ${trade.reason}",
                        fontWeight = FontWeight.SemiBold
                    )

                    Text(
                        "Entry: ${trade.entryPrice}  →  Exit: ${trade.exitPrice}"
                    )

                    Text(
                        "PnL: ${trade.pnl.setScale(2, RoundingMode.DOWN)} USDT",
                        color = if (trade.pnl >= BigDecimal.ZERO) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun RiskToolScreen() {

    var balance by remember { mutableStateOf("10000") }
    var risk by remember { mutableStateOf("1") }
    var entry by remember { mutableStateOf("100000") }
    var stop by remember { mutableStateOf("98000") }

    var result by remember {
        mutableStateOf<BigDecimal?>(null)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "محاسبه‌گر مدیریت ریسک",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            OutlinedTextField(
                value = balance,
                onValueChange = { balance = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("سرمایه حساب") }
            )
        }

        item {
            OutlinedTextField(
                value = risk,
                onValueChange = { risk = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("ریسک درصدی") }
            )
        }

        item {
            OutlinedTextField(
                value = entry,
                onValueChange = { entry = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("قیمت ورود") }
            )
        }

        item {
            OutlinedTextField(
                value = stop,
                onValueChange = { stop = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("حد ضرر") }
            )
        }

        item {
            Button(
                onClick = {
                    val calculated = RiskCalculator.calculate(
                        accountBalance = balance.toBigDecimalOrNull()
                            ?: BigDecimal.ZERO,
                        riskPercent = risk.toBigDecimalOrNull()
                            ?: BigDecimal.ZERO,
                        entryPrice = entry.toBigDecimalOrNull()
                            ?: BigDecimal.ZERO,
                        stopPrice = stop.toBigDecimalOrNull()
                            ?: BigDecimal.ZERO
                    )

                    result = calculated.positionSize
                }
            ) {
                Text("محاسبه")
            }
        }

        result?.let { positionSize ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("نتیجه", fontWeight = FontWeight.Bold)
                        Text("حجم پیشنهادی: $positionSize")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileScreen(
    repository: AcademyRepository
) {
    val completed = repository.totalCompletedLessons()
    val total = repository.totalLessons()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "پروفایل",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("وضعیت آموزش")
                Text("$completed از $total درس تکمیل شده")
                Text("اطلاعات آموزشی روی همین دستگاه ذخیره می‌شود.")
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("BAZR Wallet")
                Text(
                    "کیف پول واقعی BAZR در فاز بعدی به‌صورت مستقل به این اپ اضافه می‌شود."
                )
            }
        }
    }
}



