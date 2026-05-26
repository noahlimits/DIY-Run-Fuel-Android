package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.theme.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = PageBackground
                ) { innerPadding ->
                    CalculatorScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorScreen(
    modifier: Modifier = Modifier,
    viewModel: CalculatorViewModel = viewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val results = remember(state) { calculateResults(state) }
    val focusManager = LocalFocusManager.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PageBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { focusManager.clearFocus() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp, horizontal = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 920.dp)
                    .fillMaxWidth()
                    .background(CardBackground, RoundedCornerShape(8.dp))
                    .border(1.dp, PanelBorder, RoundedCornerShape(8.dp))
                    .padding(18.dp)
            ) {
            // Header Section
            HeaderView(
                subtitle = results.subtitle,
                ratioLabel = results.ratioLabel,
                doseMode = state.doseMode
            )

            Spacer(modifier = Modifier.height(16.dp))
            Divider(color = SectionDivider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(16.dp))

            // Control Surface Section
            ControlSurface(
                state = state,
                viewModel = viewModel
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Result Summary Strip
            ResultSummaryStrip(results = results)

            // Optional Flask Distribution Note
            if (results.finalVolumeMl > 500.0 && results.flaskNoteTitle != null && results.flaskNoteBody != null) {
                Spacer(modifier = Modifier.height(16.dp))
                FlaskNoteView(
                    title = results.flaskNoteTitle,
                    body = results.flaskNoteBody
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Divider(color = SectionDivider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(20.dp))

            // Dry Ingredients Section
            DryIngredientsSection(
                hydrogelMode = state.hydrogelMode,
                ingredients = results.dryIngredients
            )

            Spacer(modifier = Modifier.height(20.dp))
            Divider(color = SectionDivider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(20.dp))

            // Mixing Basics Instructions
            MixingBasicsSection(
                hydrogelMode = state.hydrogelMode,
                starterCarbs = results.starterCarbs
            )

            Spacer(modifier = Modifier.height(20.dp))
            Divider(color = SectionDivider, thickness = 1.dp)
            Spacer(modifier = Modifier.height(20.dp))

            // Research Notes Links
            ResearchNotesSection()
        }
    }
}
}

@Composable
fun HeaderView(
    subtitle: String,
    ratioLabel: String,
    doseMode: DoseMode
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "MIX BY DOSING TARGET",
            color = GreenAccent,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "DIY Run Fuel Calculator",
            color = TextPrimary,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Fructose : Glucose = $ratioLabel",
            color = GreenText,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun ControlSurface(
    state: CalculatorState,
    viewModel: CalculatorViewModel
) {
    val focusManager = LocalFocusManager.current

    // Adaptive grid-like placement depending on space
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Row 1: Carb Source & Fructose-to-Glucose Ratio
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomDropdown(
                label = "Carbohydrate Source",
                selectedValue = state.carbSource.name,
                options = listOf("Sucrose", "Fructose"),
                displayNames = listOf("Sucrose (Table Sugar)", "Pure Fructose"),
                onSelect = { name ->
                    val source = if (name == "Sucrose") CarbSource.Sucrose else CarbSource.Fructose
                    viewModel.updateCarbSource(source)
                },
                testTag = "carb_source_dropdown",
                modifier = Modifier.weight(1f)
            )

            CustomDropdown(
                label = "Fructose : Glucose Ratio",
                selectedValue = state.ratioChoice,
                options = listOf("0.8", "1", "0.5", "custom"),
                displayNames = listOf("0.8 : 1 (Modern High)", "1 : 1 (Equal Ratio)", "0.5 : 1 (Classic 2:1)", "Custom Ratio"),
                onSelect = { choice ->
                    viewModel.updateRatioChoice(choice)
                },
                testTag = "fg_ratio_dropdown",
                modifier = Modifier.weight(1f)
            )
        }

        // Custom Ratio Numeric Input (Self-cleans on focus changes or done)
        if (state.ratioChoice == "custom") {
            var customFGText by remember { mutableStateOf(formatNumber(state.customRatio)) }
            LaunchedEffect(state.customRatio) {
                val currentDouble = customFGText.toDoubleOrNull()
                if (currentDouble != state.customRatio) {
                    customFGText = formatNumber(state.customRatio)
                }
            }
            CustomTextField(
                value = customFGText,
                onValueChange = { input ->
                    customFGText = input
                    val parsed = input.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        viewModel.updateCustomRatio(parsed)
                    }
                },
                label = "Custom F:G Ratio (e.g. 0.8)",
                testTag = "custom_fg_input",
                onFocusLost = {
                    val parsed = customFGText.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        viewModel.updateCustomRatio(0.8)
                        customFGText = "0.8"
                    } else {
                        viewModel.updateCustomRatio(parsed)
                        customFGText = formatNumber(parsed)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Row 2: Dose By Mode & Carbs/Hour Choice
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CustomDropdown(
                label = "Dose By",
                selectedValue = if (state.doseMode == DoseMode.Servings) "servings" else "runTime",
                options = listOf("servings", "runTime"),
                displayNames = listOf("Servings", "Run Time Duration"),
                onSelect = { choice ->
                    val mode = if (choice == "servings") DoseMode.Servings else DoseMode.RunTime
                    viewModel.updateDoseMode(mode)
                },
                testTag = "dose_by_dropdown",
                modifier = Modifier.weight(1f)
            )

            CustomDropdown(
                label = "Carbohydrate Target",
                selectedValue = state.carbRateChoice,
                options = listOf("60", "80", "90", "120", "custom"),
                displayNames = listOf("60 g / hour", "80 g / hour", "90 g / hour", "120 g / hour", "Custom Target"),
                onSelect = { choice ->
                    viewModel.updateCarbRateChoice(choice)
                },
                testTag = "carbs_hour_dropdown",
                modifier = Modifier.weight(1f)
            )
        }

        // Custom Carbs text/stepper (Visible only if Target carb choice is Custom)
        if (state.carbRateChoice == "custom") {
            var customCarbsText by remember { mutableStateOf(state.customCarbsPerHour.toInt().toString()) }
            LaunchedEffect(state.customCarbsPerHour) {
                val currentDouble = customCarbsText.toDoubleOrNull()
                if (currentDouble != state.customCarbsPerHour) {
                    customCarbsText = state.customCarbsPerHour.toInt().toString()
                }
            }
            CustomStepper(
                value = customCarbsText,
                onValueChange = { input ->
                    customCarbsText = input
                    val parsed = input.toDoubleOrNull()
                    if (parsed != null && parsed > 0.0) {
                        viewModel.updateCustomCarbsPerHour(parsed)
                    }
                },
                onMinus = {
                    viewModel.decrementCustomCarbs()
                },
                onPlus = {
                    viewModel.incrementCustomCarbs()
                },
                label = "Custom Carbs ratePerHour (g/hr)",
                minusDisabled = state.customCarbsPerHour <= 1.0,
                minusTestTag = "custom_carbs_stepper_minus",
                plusTestTag = "custom_carbs_stepper_plus",
                inputTestTag = "custom_g_hr_input",
                onFocusLost = {
                    val parsed = customCarbsText.toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        viewModel.updateCustomCarbsPerHour(80.0)
                        customCarbsText = "80"
                    } else {
                        viewModel.updateCustomCarbsPerHour(parsed)
                        customCarbsText = parsed.toInt().toString()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Row 3: Servings Stepper vs Run Time (Hours/Minutes) Steppers
        AnimatedContent(
            targetState = state.doseMode,
            transitionSpec = { fadeIn(animationSpec = spring()) togetherWith fadeOut(animationSpec = spring()) },
            label = "DosingControlsTransition"
        ) { mode ->
            if (mode == DoseMode.Servings) {
                var servingsText by remember { mutableStateOf(formatNumber(state.servings)) }
                LaunchedEffect(state.servings) {
                    val currentDouble = servingsText.toDoubleOrNull()
                    if (currentDouble != state.servings) {
                        servingsText = formatNumber(state.servings)
                    }
                }
                CustomStepper(
                    value = servingsText,
                    onValueChange = { input ->
                        servingsText = input
                        val parsed = input.toDoubleOrNull()
                        if (parsed != null && parsed >= 1.0) {
                            viewModel.updateServings(parsed)
                        }
                    },
                    onMinus = {
                        viewModel.decrementServings()
                    },
                    onPlus = {
                        viewModel.incrementServings()
                    },
                    label = "Servings",
                    minusDisabled = state.servings <= 1.0,
                    minusTestTag = "servings_stepper_minus",
                    plusTestTag = "servings_stepper_plus",
                    inputTestTag = "servings_input",
                    onFocusLost = {
                        val parsed = servingsText.toDoubleOrNull()
                        if (parsed == null || parsed < 1.0) {
                            viewModel.updateServings(1.0)
                            servingsText = "1"
                        } else {
                            viewModel.updateServings(parsed)
                            servingsText = formatNumber(parsed)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    var hoursText by remember { mutableStateOf(state.runHours.toString()) }
                    var minutesText by remember { mutableStateOf(state.runMinutes.toString()) }

                    LaunchedEffect(state.runHours) {
                        val currentInt = hoursText.toIntOrNull()
                        if (currentInt != state.runHours) {
                            hoursText = state.runHours.toString()
                        }
                    }

                    LaunchedEffect(state.runMinutes) {
                        val currentInt = minutesText.toIntOrNull()
                        if (currentInt != state.runMinutes) {
                            minutesText = state.runMinutes.toString()
                        }
                    }

                    CustomStepper(
                        value = hoursText,
                        onValueChange = { input ->
                            hoursText = input
                            val parsed = input.toIntOrNull()
                            if (parsed != null && parsed >= 0) {
                                viewModel.updateRuntime(parsed, state.runMinutes)
                            }
                        },
                        onMinus = {
                            viewModel.adjustRuntimeHours(-1)
                        },
                        onPlus = {
                            viewModel.adjustRuntimeHours(1)
                        },
                        label = "Run Hours",
                        minusDisabled = (state.runHours * 60 + state.runMinutes) <= 15 || state.runHours <= 0,
                        minusTestTag = "hours_stepper_minus",
                        plusTestTag = "hours_stepper_plus",
                        inputTestTag = "hours_input",
                        onFocusLost = {
                            val parsed = hoursText.toIntOrNull()
                            if (parsed == null || parsed < 0) {
                                viewModel.updateRuntime(1, state.runMinutes)
                                hoursText = state.runHours.toString()
                            } else {
                                viewModel.updateRuntime(parsed, state.runMinutes)
                                hoursText = state.runHours.toString()
                                minutesText = state.runMinutes.toString()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )

                    CustomStepper(
                        value = minutesText,
                        onValueChange = { input ->
                            minutesText = input
                            val parsed = input.toIntOrNull()
                            if (parsed != null && parsed >= 0) {
                                viewModel.updateRuntime(state.runHours, parsed)
                            }
                        },
                        onMinus = {
                            viewModel.adjustRuntimeMinutes(-15)
                        },
                        onPlus = {
                            viewModel.adjustRuntimeMinutes(15)
                        },
                        label = "Run Minutes",
                        minusDisabled = (state.runHours * 60 + state.runMinutes) <= 15,
                        minusTestTag = "minutes_stepper_minus",
                        plusTestTag = "minutes_stepper_plus",
                        inputTestTag = "minutes_input",
                        onFocusLost = {
                            val parsed = minutesText.toIntOrNull()
                            if (parsed == null || parsed < 0) {
                                viewModel.updateRuntime(state.runHours, 0)
                                minutesText = state.runMinutes.toString()
                            } else {
                                viewModel.updateRuntime(state.runHours, parsed)
                                hoursText = state.runHours.toString()
                                minutesText = state.runMinutes.toString()
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Hydrogel Technology Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(InputBackground)
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hydrogel Mode",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Include organic pectin & sodium alginate for water-activation.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 15.sp
                )
            }
            Switch(
                checked = state.hydrogelMode,
                onCheckedChange = { viewModel.updateHydrogelMode(it) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = GreenText,
                    uncheckedThumbColor = TextSecondary,
                    uncheckedTrackColor = SectionDivider
                ),
                modifier = Modifier.testTag("hydrogel_switch")
            )
        }
    }
}

@Composable
fun ResultSummaryStrip(results: CalculatorResults) {
    // Lay out in 2x2 grid on standard phone, or single elegant strip on tablet width
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResultCard(
                label = "Total Carbs",
                value = formatGrams(results.totalCarbs),
                testTag = "total_carbs_card",
                modifier = Modifier.weight(1f)
            )
            ResultCard(
                label = "Calories",
                value = "${results.calories} kcal",
                testTag = "calories_card",
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResultCard(
                label = "Finished Volume",
                value = formatMl(results.finalVolumeMl),
                testTag = "finished_volume_card",
                modifier = Modifier.weight(1f)
            )
            ResultCard(
                label = "Dry Mix Weight",
                value = formatGrams(results.totalDryMix),
                testTag = "dry_mix_card",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ResultCard(
    label: String,
    value: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 66.dp)
            .background(DarkResultCard, RoundedCornerShape(8.dp))
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = label.uppercase(),
            color = ResultCardMutedText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            color = Color.White,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FlaskNoteView(
    title: String,
    body: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(VolumeNoteBackground)
            .border(1.dp, VolumeNoteBorder, RoundedCornerShape(8.dp))
            .testTag("flask_note_card")
            .padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = AppIcons.Info,
            contentDescription = "Flask Split Information",
            tint = GreenText,
            modifier = Modifier
                .size(20.dp)
                .offset(y = 2.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = GreenText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                color = TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 16.sp
            )
        }
    }
}

@Composable
fun DryIngredientsSection(
    hydrogelMode: Boolean,
    ingredients: List<Ingredient>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dry_ingredients_container")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Dry Ingredients",
                color = TextPrimary,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            val badgeBg = if (hydrogelMode) VolumeNoteBackground else InputBackground
            val badgeTextColor = if (hydrogelMode) GreenText else TextSecondary
            val label = if (hydrogelMode) "Hydrogel on" else "Straight carbs"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = label.uppercase(),
                    color = badgeTextColor,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SectionDivider, RoundedCornerShape(8.dp))
                .background(CardBackground)
        ) {
            ingredients.forEachIndexed { idx, ing ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = ing.name,
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatGrams(ing.grams),
                        color = GreenText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (idx < ingredients.size - 1) {
                    Divider(color = SectionDivider, thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
fun MixingBasicsSection(
    hydrogelMode: Boolean,
    starterCarbs: Double
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mixing_basics_container")
    ) {
        Text(
            text = "Mixing Basics",
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Dry Mix Instruction Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(InputBackground, RoundedCornerShape(8.dp))
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "DRY MIX",
                color = GreenText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (hydrogelMode) {
                Text(
                    text = "1. Put about ${formatGrams(starterCarbs)} of the main carb powder in a dry container.\n" +
                           "2. Add pectin and sodium alginate, then shake or whisk very thoroughly.\n" +
                           "3. Add the remaining carb powders and mix until uniform.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "* Dispersing pectin and sodium alginate into carb powder first helps prevent gummy clumps when the powder hits water.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 16.sp,
                    modifier = Modifier.alpha(0.9f)
                )
            } else {
                Text(
                    text = "1. Weigh the carb powders.\n" +
                           "2. Combine in a dry container with a lid.\n" +
                           "3. Shake or stir until uniform.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodySmall,
                    lineHeight = 18.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Into The Flask Instruction Block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(InputBackground, RoundedCornerShape(8.dp))
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "INTO THE FLASK",
                color = GreenText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "1. Add part of the water first.\n" +
                       "2. Add dry mix, cap, and shake hard.\n" +
                       "3. Top up each flask to 500 ml, or top the partial flask to its listed volume.",
                color = TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
fun ResearchNotesSection() {
    val uriHandler = LocalUriHandler.current

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Notes and Research Links",
            color = TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Pectin type matters guidance card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(InputBackground, RoundedCornerShape(8.dp))
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp))
                .padding(14.dp)
        ) {
            Text(
                text = "PECTIN TYPE MATTERS",
                color = GreenText,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Use dry, powdered regular fruit pectin, ideally standard high-methoxyl pectin if the label names the type. Do not use liquid pectin, and skip low-sugar or no-sugar pectins that are calcium-activated or labeled low-methoxyl. Those products are formulated for a different gelling system and may behave differently in this mix. Blend the powder thoroughly into the dry carb base before adding water.",
                color = TextPrimary,
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 18.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Research Insights",
            color = TextPrimary,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Hydrogel mode may feel smoother for some users at high carb intakes, but evidence is mixed. Multiple transportable carb ratios use both glucose and fructose transport pathways; classic 2:1 glucose:fructose equals 0.5:1 Fructose:Glucose, while newer high-carb approaches often sit closer to 0.8:1 or 1:1.",
            color = TextSecondary,
            style = MaterialTheme.typography.bodySmall,
            lineHeight = 18.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        // Study links
        val links = listOf(
            "2:1 glucose-fructose performance study" to "https://pubmed.ncbi.nlm.nih.gov/18202575/",
            "Multiple transportable carbs and fluid delivery" to "https://research.birmingham.ac.uk/en/publications/multiple-transportable-carbohydrates-enhance-gastric-emptying-and/",
            "120 vs. 90 vs. 60 g/hour trail-marathon study" to "https://pmc.ncbi.nlm.nih.gov/articles/PMC7400827/",
            "Hydrogel review with mixed findings" to "https://pubmed.ncbi.nlm.nih.gov/32707564/"
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            links.forEach { (title, url) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { uriHandler.openUri(url) }
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Launch,
                        contentDescription = "External Link",
                        tint = LinkGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title,
                        color = LinkGreen,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun CustomDropdown(
    label: String,
    selectedValue: String,
    options: List<String>,
    displayNames: List<String>,
    onSelect: (String) -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMutedLabel,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(InputBackground, RoundedCornerShape(8.dp))
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp))
                .clickable { expanded = !expanded }
                .padding(horizontal = 12.dp)
                .testTag(testTag),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val index = options.indexOf(selectedValue)
                val displayText = if (index >= 0) displayNames[index] else selectedValue
                Text(
                    text = displayText,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = if (expanded) AppIcons.ChevronUp else AppIcons.ChevronDown,
                    contentDescription = "Dropdown Indicator",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .background(CardBackground)
                    .border(1.dp, PanelBorder, RoundedCornerShape(8.dp))
            ) {
                options.forEachIndexed { idx, value ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = displayNames[idx],
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        },
                        onClick = {
                            onSelect(value)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    testTag: String,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocusedBefore by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMutedLabel,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { onFocusLost() }
            ),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(InputBackground, RoundedCornerShape(8.dp))
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp))
                .onFocusChanged { focusState ->
                    if (focusState.isFocused) {
                        isFocusedBefore = true
                    } else if (isFocusedBefore) {
                        isFocusedBefore = false
                        onFocusLost()
                    }
                }
                .testTag(testTag)
                .padding(horizontal = 12.dp),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        innerTextField()
                    }
                }
            }
        )
    }
}

@Composable
fun CustomStepper(
    value: String,
    onValueChange: (String) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    label: String,
    minusDisabled: Boolean,
    minusTestTag: String,
    plusTestTag: String,
    inputTestTag: String,
    onFocusLost: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFocusedBefore by remember { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = TextMutedLabel,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(InputBackground, RoundedCornerShape(8.dp))
                .border(1.dp, InputBorder, RoundedCornerShape(8.dp)),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Minus Button
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .clickable(enabled = !minusDisabled, onClick = onMinus)
                    .then(if (minusDisabled) Modifier.alpha(0.4f) else Modifier),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Minus,
                    contentDescription = "Minus",
                    tint = GreenText,
                    modifier = Modifier
                        .size(16.dp)
                        .testTag(minusTestTag)
                )
            }

            // Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(InputBorder)
            )

            // Dynamic text/stepper value
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { onFocusLost() }
                ),
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                ),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .onFocusChanged { focusState ->
                        if (focusState.isFocused) {
                            isFocusedBefore = true
                        } else if (isFocusedBefore) {
                            isFocusedBefore = false
                            onFocusLost()
                        }
                    }
                    .testTag(inputTestTag),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        innerTextField()
                    }
                }
            )

            // Divider
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(InputBorder)
            )

            // Plus Button
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .clickable(onClick = onPlus),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Plus,
                    contentDescription = "Plus",
                    tint = GreenText,
                    modifier = Modifier
                        .size(16.dp)
                        .testTag(plusTestTag)
                )
            }
        }
    }
}
