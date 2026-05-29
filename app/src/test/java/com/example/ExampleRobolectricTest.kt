package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ActivityScenario
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.test.core.app.ApplicationProvider
import android.app.Application
import com.example.data.AppDatabase
import com.example.data.RetailRepository
import com.example.ui.RetailViewModel

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule
  val composeTestRule = createComposeRule()

  @Test
  fun testMainActivityLaunch() {
    ActivityScenario.launch(MainActivity::class.java).use { scenario ->
      scenario.onActivity { activity ->
        assert(activity != null)
      }
    }
  }

  @Test
  fun testRenderAllScreens() {
    val context = ApplicationProvider.getApplicationContext<Application>()
    val database = AppDatabase.getDatabase(context)
    val repository = RetailRepository(database.retailDao())
    val viewModel = RetailViewModel(context, repository)

    composeTestRule.setContent {
      MainAppLayout(viewModel)
    }

    composeTestRule.waitForIdle()

    // Cycle through all tabs and force Compose to layout and draw each one
    val tabs = listOf("dashboard", "products", "sales", "calculator", "reports", "ai")
    for (tab in tabs) {
      viewModel.selectTab(tab)
      viewModel.toggleCurrency()
      composeTestRule.waitForIdle()
    }
  }
}
