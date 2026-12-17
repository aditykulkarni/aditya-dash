package com.example.opendash.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.opendash.data.SavedLocation
import com.example.opendash.data.VehicleStore
import com.example.opendash.ui.OpenDashIcons
import com.example.opendash.ui.components.*
import com.example.opendash.ui.theme.*
import com.example.opendash.viewmodel.ConnectionState
import com.example.opendash.viewmodel.RidesViewModel
import com.example.opendash.viewmodel.RouteViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Home, built for a glance with gloves on: dash status as one big tappable card,
 * one big "Where to?" button, saved places as large tiles, then the last ride.
 */
@Composable
fun HomeScreen(
    conn: ConnectionState,
    onNavigate: (String) -> Unit,
    routeViewModel: RouteViewModel = viewModel(),
    ridesViewModel: RidesViewModel = viewModel(),
) {
    val saved by routeViewModel.saved.collectAsState()
    val rides by ridesViewModel.rides.collectAsState()
    val vehicles by VehicleStore.vehicles.collectAsState()
    val activeVehicleId by VehicleStore.activeVehicleId.collectAsState()
    val activeVehicle = vehicles.firstOrNull { it.id == activeVehicleId } ?: vehicles.first()
    val scheme = MaterialTheme.colorScheme

    val (statusLabel, statusSub, statusColor) = when (conn) {
        ConnectionState.Connected -> Triple("Dash live", "Streaming. You can lock the phone.", Ok)
        ConnectionState.Searching -> Triple("Connecting…", "Joining the dash Wi-Fi and signing in", Warn)
        ConnectionState.Offline   -> Triple("Dash not connected", "Tap to connect", scheme.onSurfaceVariant)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                "Aditya Dash",
                color = scheme.onSurface, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                fontFamily = GeistFamily, letterSpacing = (-0.4).sp, modifier = Modifier.weight(1f),
            )
            Text(
                activeVehicle.title, color = scheme.onSurfaceVariant, fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }

        // Dash status: the whole card opens the dash screen.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(scheme.surfaceContainer)
                .border(2.dp, statusColor, RoundedCornerShape(22.dp))
                .clickable(role = Role.Button, onClickLabel = "Open dash") { onNavigate("dash") }
                .padding(horizontal = 18.dp, vertical = 14.dp),
        ) {
            Box(Modifier.size(16.dp).clip(CircleShape).background(statusColor))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(statusLabel, color = scheme.onSurface, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = GeistFamily)
                Text(statusSub, color = scheme.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp))
            }
            Icon(OpenDashIcons.ChevronRight, contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(28.dp))
        }

        // Primary action.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(scheme.primary)
                .clickable(role = Role.Button) { routeViewModel.clear(); onNavigate("route") }
                .padding(horizontal = 22.dp),
        ) {
            Icon(OpenDashIcons.Search, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Text("Where to?", color = scheme.onPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold, fontFamily = GeistFamily)
        }

        SectionLabel("Saved places")
        if (saved.isEmpty()) {
            Text(
                "Search for a place, or share one from Google Maps, then tap Save place.",
                color = scheme.onSurfaceVariant, fontSize = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(scheme.surfaceContainer)
                    .padding(18.dp),
            )
        } else {
            saved.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { loc ->
                        PlaceTile(loc, Modifier.weight(1f)) {
                            routeViewModel.selectSaved(loc); onNavigate("route")
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        SectionLabel("Rides")
        if (rides.isEmpty()) {
            Text(
                "Rides are recorded on their own while the dash is connected.",
                color = scheme.onSurfaceVariant, fontSize = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(scheme.surfaceContainer)
                    .padding(18.dp),
            )
        } else {
            val last = rides.first()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(scheme.surfaceContainer)
                    .clickable(role = Role.Button) { onNavigate("rides") }
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(formatRideDate(last.startMs), color = scheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${formatRideDuration(last.durationSec)} · ${rides.size} rides, %.0f km in all".format(rides.sumOf { it.distanceKm }),
                        color = scheme.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text("%.1f km".format(last.distanceKm), color = scheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = GeistMonoFamily)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 17.sp,
        fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 4.dp, top = 4.dp),
    )
}

@Composable
private fun PlaceTile(loc: SavedLocation, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(OpenDashIcons.LocationPin, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(26.dp))
        Text(loc.name, color = scheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (loc.note.isNotBlank()) {
            Text(loc.note, color = scheme.onSurfaceVariant, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

private fun formatRideDate(timeMs: Long): String =
    SimpleDateFormat("EEE d MMM, h:mm a", Locale.getDefault()).format(Date(timeMs))

private fun formatRideDuration(seconds: Long): String {
    val hours = seconds / 3600
    val minutes = (seconds % 3600) / 60
    return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
}
