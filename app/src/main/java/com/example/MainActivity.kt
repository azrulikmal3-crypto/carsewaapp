package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.AgreementRepository
import com.example.ui.AgreementsViewModel
import com.example.ui.screens.AgreementDetailScreen
import com.example.ui.screens.AgreementFormScreen
import com.example.ui.screens.AgreementsListScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.TermsGuideScreen
import com.example.ui.theme.RentalMemoTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_LIST = "agreements"
const val ROUTE_FORM_NEW = "agreement/new"
const val ROUTE_FORM_EDIT = "agreement/{agreementId}/edit"
const val ROUTE_DETAIL = "agreement/{agreementId}"
const val ROUTE_TERMS = "terms"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RentalMemoTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        key(uid) {
            AuthenticatedApp(currentUserId = uid)
        }
    }
}

@Composable
private fun AuthenticatedApp(currentUserId: String) {
    val navController = rememberNavController()
    val viewModel: AgreementsViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AgreementsViewModel(
                    repository = AgreementRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    NavHost(
        navController = navController,
        startDestination = ROUTE_LIST
    ) {
        composable(ROUTE_LIST) {
            AgreementsListScreen(
                viewModel = viewModel,
                onCreateNew = { navController.navigate(ROUTE_FORM_NEW) },
                onOpenDetail = { id -> navController.navigate("agreement/$id") },
                onOpenTermsGuide = { navController.navigate(ROUTE_TERMS) }
            )
        }
        composable(ROUTE_FORM_NEW) {
            AgreementFormScreen(
                viewModel = viewModel,
                editingAgreementId = null,
                onBack = { navController.popBackStack() },
                onSaved = { savedId ->
                    navController.navigate("agreement/$savedId") {
                        popUpTo(ROUTE_LIST)
                    }
                }
            )
        }
        composable(
            route = ROUTE_FORM_EDIT,
            arguments = listOf(navArgument("agreementId") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("agreementId")
            AgreementFormScreen(
                viewModel = viewModel,
                editingAgreementId = id,
                onBack = { navController.popBackStack() },
                onSaved = { navController.popBackStack() }
            )
        }
        composable(
            route = ROUTE_DETAIL,
            arguments = listOf(navArgument("agreementId") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("agreementId").orEmpty()
            AgreementDetailScreen(
                viewModel = viewModel,
                agreementId = id,
                onBack = { navController.popBackStack() },
                onEdit = { editId -> navController.navigate("agreement/$editId/edit") }
            )
        }
        composable(ROUTE_TERMS) {
            TermsGuideScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
