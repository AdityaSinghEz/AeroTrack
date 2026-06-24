package com.aerotrack.app.ui.screen
//
//import android.widget.Toast
//import androidx.compose.foundation.layout.*
//import androidx.compose.material3.*
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.LaunchedEffect
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.text.font.FontFamily
//import com.aerotrack.app.viewmodel.AircraftUiState
//import com.aerotrack.app.viewmodel.AircraftViewModel
//import androidx.compose.foundation.background
//import androidx.compose.foundation.lazy.LazyColumn
//import androidx.compose.foundation.lazy.items
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.platform.LocalContext
//import androidx.compose.ui.unit.dp
//import androidx.lifecycle.viewmodel.compose.viewModel
//import com.aerotrack.app.data.model.Flight
//
//@Composable
//fun AircraftScreen(
//    viewModel: AircraftViewModel = viewModel(),
//    apiKey: String
//) {
//    val context = LocalContext.current
//
//    LaunchedEffect(Unit) {
//        Toast.makeText(context, apiKey, Toast.LENGTH_SHORT)
//        viewModel.loadAircraft(apiKey)
//    }
//
//    AircraftScreenContent(viewModel)
//}
//
//@Composable
//fun AircraftScreenContent(viewModel: AircraftViewModel) {
//
//    val state = viewModel.uiState
//
//    when (state) {
//        is AircraftUiState.Loading -> {
//            LoadingView()
//        }
//
//        is AircraftUiState.Success -> {
//            AircraftListScreen(flights = state.flights)
//        }
//
//        is AircraftUiState.Error -> {
//            ErrorView(state.message)
//        }
//    }
//}
//
//@Composable
//fun AircraftListScreen(
//    flights: List<Flight>
//) {
//    Column(
//        modifier = Modifier
//            .fillMaxSize()
//            .background(Color(0xFFF5F5F5))
//            .padding(12.dp)
//    ) {
//
//        Text(
//            text = "Aircraft (${flights.size})",
//            style = MaterialTheme.typography.titleMedium,
//            color = Color.Black
//        )
//
//        Spacer(modifier = Modifier.height(12.dp))
//
//        LazyColumn(
//            verticalArrangement = Arrangement.spacedBy(8.dp)
//        ) {
//            items(flights) { flight ->
//                AircraftRow(flight)
//            }
//        }
//    }
//}
//
//@Composable
//fun AircraftRow(flight: Flight) {
//    Column(
//        modifier = Modifier
//            .fillMaxWidth()
//            .background(Color.White)
//            .padding(12.dp)
//    ) {
//
//        Text(
//            text = "${flight.ident}",
//            style = MaterialTheme.typography.bodyLarge,
//            color = Color.Black
//        )
//
//        Text(
//            text = flight.aircraftType ?: "Unknown aircraft",
//            style = MaterialTheme.typography.bodySmall,
//            color = Color.Gray
//        )
//
//        Spacer(modifier = Modifier.height(6.dp))
//
//        val pos = flight.lastPosition
//
//        Text(
//            text = if (pos != null) {
//                "${pos.latitude}, ${pos.longitude} • ${pos.altitude * 100} ft • ${pos.groundSpeed} kt"
//            } else {
//                "No position data"
//            },
//            style = MaterialTheme.typography.bodySmall,
//            color = Color.DarkGray
//        )
//
//        Text(
//            text = "${flight.origin?.codeIata ?: "???"} → ${flight.destination?.codeIata ?: "???"}",
//            style = MaterialTheme.typography.bodySmall,
//            color = Color.Gray
//        )
//    }
//}
//
//@Composable
//fun LoadingView() {
//    Box(
//        modifier = Modifier.fillMaxSize(),
//        contentAlignment = Alignment.Center
//    ) {
//        CircularProgressIndicator()
//    }
//}
//
//@Composable
//fun ErrorView(message: String) {
//    Box(
//        modifier = Modifier.fillMaxSize(),
//        contentAlignment = Alignment.Center
//    ) {
//        Text(
//            text = message,
//            color = Color.Red
//        )
//    }
//}