@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.appkit.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.PreviewHost

/** Text boxes, and the optional check card, for [OnboardingStep.TextInputStep]. */
@Composable
fun OnboardingTextInputStepBody(
  step: OnboardingStep.TextInputStep,
  answers: OnboardingAnswers,
  onUpdateAnswers: ((OnboardingAnswers) -> OnboardingAnswers) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    step.fields.forEachIndexed { index, field ->
      OnboardingTextFieldRow(
        stepId = step.id,
        field = field,
        value = answers.fieldValue(step.id, field),
        isLast = index == step.fields.lastIndex,
        onValueChange = { value -> onUpdateAnswers { it.withFieldValue(step.id, field, value) } },
      )
    }
    step.check?.let { OnboardingSetupItemCard(item = it) }
  }
}

@Composable
private fun OnboardingTextFieldRow(
  stepId: String,
  field: OnboardingTextField,
  value: String,
  isLast: Boolean,
  onValueChange: (String) -> Unit,
) {
  var hadFocus by remember(stepId, field.id) { mutableStateOf(false) }
  val labels = LocalOnboardingFlowLabels.current
  val focusManager = LocalFocusManager.current
  var visited by remember(stepId, field.id) { mutableStateOf(false) }
  var revealed by remember(stepId, field.id) { mutableStateOf(false) }
  // An error while the first characters are still being typed is noise: wait until the field is
  // left.
  val error = if (visited && value.isNotBlank()) field.validate(value) else null

  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier =
      Modifier.fillMaxWidth().onFocusChanged { focus ->
        if (focus.isFocused) hadFocus = true else if (hadFocus) visited = true
      },
    label = { Text(field.label) },
    placeholder = field.placeholder?.let { { Text(it) } },
    supportingText = (error ?: field.helperText)?.let { { Text(it) } },
    isError = error != null,
    singleLine = field.singleLine,
    shape = RoundedCornerShape(16.dp),
    keyboardOptions =
      KeyboardOptions(
        keyboardType = field.keyboardType,
        autoCorrectEnabled = if (field.secret) false else null,
        imeAction =
          when {
            !field.singleLine -> ImeAction.Default
            isLast -> ImeAction.Done
            else -> ImeAction.Next
          },
      ),
    keyboardActions =
      KeyboardActions(
        onDone = { focusManager.clearFocus() },
      ),
    visualTransformation =
      if (field.secret && !revealed) PasswordVisualTransformation() else VisualTransformation.None,
    trailingIcon =
      if (field.secret) {
        {
          TextButton(onClick = { revealed = !revealed }, shapes = ButtonDefaults.shapes()) {
            Text(
              if (revealed) labels.hideSecret else labels.showSecret,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      } else null,
  )
}

@Preview(name = "Text step light", showBackground = true)
@Composable
private fun OnboardingTextStepLightPreview() {
  PreviewHost(darkTheme = false, fillMaxSize = false) { SampleTextStep() }
}

@Preview(name = "Text step dark", showBackground = true)
@Composable
private fun OnboardingTextStepDarkPreview() {
  PreviewHost(darkTheme = true, fillMaxSize = false) { SampleTextStep() }
}

@Composable
private fun SampleTextStep() {
  var answers by remember {
    mutableStateOf(OnboardingAnswers().withText("server.url", "http://192.168.1.20:8096"))
  }
  OnboardingTextInputStepBody(
    step =
      OnboardingStep.TextInputStep(
        id = "server",
        title = "Connect your server",
        subtitle = "Use the same details as in your browser.",
        fields =
          listOf(
            OnboardingTextField("url", "Server address", keyboardType = KeyboardType.Uri),
            OnboardingTextField("password", "Password", secret = true),
          ),
        check =
          OnboardingSetupItem(
            id = "connect",
            title = "Connection",
            subtitle = "Signs in once to make sure it works.",
            actionLabel = "Test connection",
            onAction = {},
          ),
      ),
    answers = answers,
    onUpdateAnswers = { answers = it(answers) },
    modifier = Modifier.padding(16.dp),
  )
}
