package com.yashaswahuh.spirit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yashaswahuh.spirit.data.model.CourseEntity
import com.yashaswahuh.spirit.engine.*
import com.yashaswahuh.spirit.ui.SpiritUiState
import com.yashaswahuh.spirit.ui.SpiritViewModel
import com.yashaswahuh.spirit.ui.components.*
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GradesScreen(state: SpiritUiState, viewModel: SpiritViewModel) {
    var selectedTermId by remember(state.activeTerm) { mutableStateOf(state.activeTerm?.id) }
    val currentTerm = state.terms.firstOrNull { it.id == selectedTermId } ?: state.activeTerm ?: state.terms.firstOrNull()
    val termCourses = remember(state.courses, currentTerm) {
        currentTerm?.let { t -> state.courses.filter { it.termId == t.id } } ?: state.courses
    }

    var marksCourse by remember { mutableStateOf<CourseEntity?>(null) }
    var gradeCourse by remember { mutableStateOf<CourseEntity?>(null) }
    var showRequiredCalc by remember { mutableStateOf(false) }
    var showSchemeSheet by remember { mutableStateOf(false) }
    var showTermManager by remember { mutableStateOf(false) }

    val termInputs = termCourses.map { c ->
        val latest = state.gradeResults.filter { it.courseId == c.id }.maxByOrNull { it.attemptNumber }
        CourseGradeInput(
            courseId = c.id,
            credits = c.credits,
            gradePoints = latest?.gradePoints,
            countsTowardGpa = c.countsTowardGpa,
            letterGrade = latest?.letterGrade,
            termNumber = currentTerm?.number ?: 1,
            attemptNumber = latest?.attemptNumber ?: 1
        )
    }
    val sgpa = GpaEngine.calculateSgpa(termInputs, state.activeScheme?.schemeData?.rounding)

    val allAttempts = state.courses.flatMap { c ->
        val tNum = state.terms.firstOrNull { it.id == c.termId }?.number ?: 1
        state.gradeResults.filter { it.courseId == c.id }.map { gr ->
            CourseGradeInput(
                courseId = c.id,
                credits = c.credits,
                gradePoints = gr.gradePoints,
                countsTowardGpa = c.countsTowardGpa,
                letterGrade = gr.letterGrade,
                termNumber = tNum,
                attemptNumber = gr.attemptNumber
            )
        }
    }
    val entryTerm = if (state.program?.entryType == "lateral") 3 else 1
    val cgpa = GpaEngine.calculateCgpa(allAttempts, state.activeScheme?.schemeData, entryTerm)

    val activeBacklogs = remember(state.courses, state.gradeResults) {
        state.courses.mapNotNull { c ->
            val latest = state.gradeResults.filter { it.courseId == c.id }.maxByOrNull { it.attemptNumber } ?: return@mapNotNull null
            if (!latest.isPassing || latest.letterGrade in setOf("F", "Ab", "AB")) c to latest else null
        }
    }
    val compsByCourse = remember(state.assessmentComponents) {
        state.assessmentComponents.groupBy { it.courseId }
    }
    val marksByCompId = remember(state.marks) {
        state.marks.associateBy { it.componentId }
    }
    val latestGradeByCourse = remember(state.gradeResults) {
        state.gradeResults.groupBy { it.courseId }.mapValues { (_, list) -> list.maxByOrNull { it.attemptNumber } }
    }
    val passMark = state.activeScheme?.schemeData?.passMark ?: 40.0
    val courseSummaries = remember(termCourses, compsByCourse, marksByCompId, state.statsByCourse, passMark) {
        termCourses.associate { course ->
            val comps = compsByCourse[course.id].orEmpty()
            val courseMarks = comps.mapNotNull { marksByCompId[it.id] }
            val marksRes = MarksEngine.calculateCourseMarks(comps, courseMarks)
            val attStats = state.statsByCourse[course.id]
            val eligibility = attStats?.let {
                MarksEngine.checkCourseEligibility(course, it, marksRes, passMark)
            }
            course.id to Triple(comps.size, marksRes, eligibility)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Marks & Grades", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text(
                            "${state.program?.degreeType ?: "Degree"} • ${state.activeScheme?.name ?: "10-Point"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { showRequiredCalc = true }) {
                            Icon(Icons.Rounded.Calculate, contentDescription = "Required Marks")
                        }
                        IconButton(onClick = { showTermManager = true }) {
                            Icon(Icons.Rounded.DateRange, contentDescription = "Terms")
                        }
                        IconButton(onClick = { showSchemeSheet = true }) {
                            Icon(Icons.Rounded.Tune, contentDescription = "Grading Scheme")
                        }
                    }
                }

                // SGPA + CGPA Hero Row
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    SpiritGradientHeroCard(modifier = Modifier.weight(1f)) {
                        Text("TERM SGPA", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(4.dp))
                        AnimatedNumericText(
                            value = sgpa.sgpa.toFloat(),
                            format = { "%.2f".format(it) },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text("${sgpa.gpaCredits.toInt()} GPA cr", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.88f))
                    }
                    SpiritGradientHeroCard(
                        modifier = Modifier.weight(1f),
                        startColor = Color(0xFF059669),
                        endColor = Color(0xFF0D9488)
                    ) {
                        Text("CUMULATIVE CGPA", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(4.dp))
                        AnimatedNumericText(
                            value = cgpa.cgpa.toFloat(),
                            format = { "%.2f".format(it) },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            if (cgpa.percentage > 0) "${"%.1f".format(cgpa.percentage)}% equiv" else "No grades yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }

                if (activeBacklogs.isNotEmpty()) {
                    SpiritCard(containerColor = MaterialTheme.colorScheme.errorContainer) {
                        Text(
                            "${activeBacklogs.size} Active Backlog(s): ${activeBacklogs.joinToString { it.first.code.ifBlank { it.first.name } }}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }

                if (state.terms.size > 1) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.terms, key = { it.id }) { t ->
                            FilterChip(
                                selected = t.id == currentTerm?.id,
                                onClick = { selectedTermId = t.id },
                                label = { Text(t.name, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }

        items(termCourses, key = { it.id }) { course ->
            val summary = courseSummaries[course.id]
            val compCount = summary?.first ?: 0
            val marksRes = summary?.second ?: MarksEngine.calculateCourseMarks(emptyList(), emptyList())
            val eligibility = summary?.third
            val latestGrade = latestGradeByCourse[course.id]

            SpiritCard(
                modifier = Modifier.animateItem(),
                accentHex = course.color
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(course.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${course.code} • ${course.credits} cr • " +
                                if (marksRes.totalWeightageEvaluated > 0) "${"%.1f".format(marksRes.totalPercentage)}% (${marksRes.totalWeightageEvaluated.toInt()}% wt)"
                                else "No marks entered",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    latestGrade?.letterGrade?.let { lg ->
                        StatusPill(
                            text = "$lg (${latestGrade.gradePoints ?: "-"})",
                            containerColor = if (latestGrade.isPassing) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (eligibility != null && !eligibility.isEligible) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Risk: ${eligibility.reasons.joinToString("; ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { marksCourse = course }, modifier = Modifier.weight(1f)) {
                        Text("Assessments ($compCount)")
                    }
                    OutlinedButton(onClick = { gradeCourse = course }, modifier = Modifier.weight(1f)) {
                        Text("Final Grade")
                    }
                }
            }
        }
    }

    marksCourse?.let { course ->
        val comps = state.assessmentComponents.filter { it.courseId == course.id }
        val marksMap = state.marks.associateBy { it.componentId }
        var aName by remember { mutableStateOf("") }
        var aMax by remember { mutableStateOf("50") }
        var aWeight by remember { mutableStateOf("30") }
        var aObt by remember { mutableStateOf("") }
        var isEndSem by remember { mutableStateOf(false) }

        ModalBottomSheet(onDismissRequest = { marksCourse = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${course.name} — Marks", style = MaterialTheme.typography.titleLarge)
                comps.forEach { comp ->
                    val m = marksMap[comp.id]
                    SpiritCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${comp.name} (wt ${comp.weightage.toInt()}%)", style = MaterialTheme.typography.titleSmall)
                            Text("${m?.obtainedMarks ?: "-"} / ${comp.maxMarks}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                HorizontalDivider()
                Text("Add Assessment", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(value = aName, onValueChange = { aName = it }, label = { Text("Name (e.g. Mid-Sem)") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = aObt, onValueChange = { aObt = it }, label = { Text("Obtained") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = aMax, onValueChange = { aMax = it }, label = { Text("Max") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = aWeight, onValueChange = { aWeight = it }, label = { Text("Wt %") }, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text("End-Semester Exam component")
                    Switch(checked = isEndSem, onCheckedChange = { isEndSem = it })
                }
                Button(
                    onClick = {
                        if (aName.isBlank()) return@Button
                        viewModel.saveAssessmentWithMark(
                            courseId = course.id,
                            name = aName.trim(),
                            maxMarks = aMax.toDoubleOrNull() ?: 50.0,
                            weightage = aWeight.toDoubleOrNull() ?: 25.0,
                            obtainedMarks = aObt.toDoubleOrNull(),
                            isEndSem = isEndSem
                        )
                        aName = ""; aObt = ""
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Save Assessment") }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    gradeCourse?.let { course ->
        val scale = state.activeScheme?.schemeData?.scale.orEmpty()
        var letter by remember { mutableStateOf(scale.firstOrNull()?.letter ?: "A") }
        var points by remember { mutableStateOf((scale.firstOrNull()?.points ?: 9.0).toString()) }
        var passing by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { gradeCourse = null },
            title = { Text("Final Grade: ${course.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (scale.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            scale.forEach { entry ->
                                FilterChip(
                                    selected = letter == entry.letter,
                                    onClick = {
                                        letter = entry.letter
                                        points = entry.points.toString()
                                        passing = entry.points > 0.0
                                    },
                                    label = { Text(entry.letter, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = letter, onValueChange = { letter = it }, label = { Text("Letter Grade") })
                    OutlinedTextField(value = points, onValueChange = { points = it }, label = { Text("Grade Points") })
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = passing, onCheckedChange = { passing = it })
                        Text("Passing Grade")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.saveFinalGrade(course.id, currentTerm?.id, letter, points.toDoubleOrNull() ?: 0.0, passing)
                    gradeCourse = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { gradeCourse = null }) { Text("Cancel") } }
        )
    }

    if (showRequiredCalc) {
        var internalPts by remember { mutableStateOf("32") }
        var endMax by remember { mutableStateOf("100") }
        var endWt by remember { mutableStateOf("60") }
        var targetTotal by remember { mutableStateOf("75") }
        val res = MarksEngine.computeRequiredEndSemMarks(
            internalObtainedWeightPoints = internalPts.toDoubleOrNull() ?: 0.0,
            endSemMaxMarks = endMax.toDoubleOrNull() ?: 100.0,
            endSemWeightage = endWt.toDoubleOrNull() ?: 60.0,
            targetTotalPercentage = targetTotal.toDoubleOrNull() ?: 75.0
        )

        AlertDialog(
            onDismissRequest = { showRequiredCalc = false },
            title = { Text("Required End-Sem Calculator") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = internalPts, onValueChange = { internalPts = it }, label = { Text("Internal Weighted Points") })
                    OutlinedTextField(value = endMax, onValueChange = { endMax = it }, label = { Text("End-Sem Max Marks") })
                    OutlinedTextField(value = endWt, onValueChange = { endWt = it }, label = { Text("End-Sem Weightage %") })
                    OutlinedTextField(value = targetTotal, onValueChange = { targetTotal = it }, label = { Text("Target Total %") })
                    SpiritCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                        Text(
                            if (res.isAchievable) "Need ${"%.1f".format(res.requiredRawMarks)} / $endMax (${"%.1f".format(res.requiredPercentage)}%)"
                            else "Not achievable (exceeds max marks: ${"%.1f".format(res.requiredRawMarks)})",
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showRequiredCalc = false }) { Text("Close") } }
        )
    }

    if (showSchemeSheet) {
        AlertDialog(
            onDismissRequest = { showSchemeSheet = false },
            title = { Text("Grading Scheme") },
            text = {
                Column {
                    state.gradingSchemes.forEach { sc ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = state.activeScheme?.id == sc.id,
                                onClick = {
                                    viewModel.updateGradingSchemeSelection(sc.id)
                                    showSchemeSheet = false
                                }
                            )
                            Text(sc.name)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSchemeSheet = false }) { Text("Done") } }
        )
    }

    if (showTermManager) {
        var newTermName by remember { mutableStateOf("Semester ${(state.terms.maxOfOrNull { it.number } ?: 0) + 1}") }
        var start by remember { mutableStateOf(LocalDate.now().toString()) }
        var end by remember { mutableStateOf(LocalDate.now().plusMonths(4).toString()) }
        ModalBottomSheet(onDismissRequest = { showTermManager = false }) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Semesters & Terms", style = MaterialTheme.typography.titleLarge)
                state.terms.forEach { t ->
                    SpiritCard(onClick = { viewModel.switchActiveTerm(t); showTermManager = false }) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(t.name, style = MaterialTheme.typography.titleSmall)
                            StatusPill(
                                text = t.status.uppercase(),
                                containerColor = if (t.status == "ongoing") MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                HorizontalDivider()
                Text("Start Next Semester", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(value = newTermName, onValueChange = { newTermName = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                }
                Button(
                    onClick = {
                        viewModel.createNewTerm(newTermName, start, end, makeActive = true)
                        showTermManager = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Create & Switch") }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
