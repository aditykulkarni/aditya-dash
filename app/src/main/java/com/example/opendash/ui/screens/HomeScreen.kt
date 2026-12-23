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

    val (statusLabel, statusSub, _) = when (conn) {
        ConnectionState.Connected -> Triple("Dash live", "Map is on the dash, you can lock the phone", Gold)
        ConnectionState.Searching -> Triple("Connecting…", "Joining the dash Wi-Fi", Warn)
        ConnectionState.Offline   -> Triple("Not connected", "Tap to join the dash Wi-Fi", scheme.onSurfaceVariant)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(
                "Aditya Dash",
                color = scheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Medium,
                fontFamily = GeistFamily, modifier = Modifier.weight(1f),
            )
            Text(
                activeVehicle.title, color = scheme.onSurfaceVariant, fontSize = 15.sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }

        // The dash itself, drawn as the instrument it is. The whole card opens the dash screen.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainer)
                .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
                .clickable(role = Role.Button, onClickLabel = "Open dash") { onNavigate("dash") }
                .padding(16.dp),
        ) {
            CircularDash(
                size = 112.dp,
                compact = true,
                live = conn == ConnectionState.Connected,
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TellTale(lit = conn == ConnectionState.Connected, dim = conn == ConnectionState.Searching)
                    Spacer(Modifier.width(8.dp))
                    Text(statusLabel, color = scheme.onSurface, fontSize = 20.sp, fontWeight = FontWeight.Medium, fontFamily = GeistFamily)
                }
                Text(statusSub, color = scheme.onSurfaceVariant, fontSize = 15.sp)
            }
        }

        // Primary action.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(scheme.primary)
                .clickable(role = Role.Button) { routeViewModel.clear(); onNavigate("route") }
                .padding(horizontal = 20.dp),
        ) {
            Icon(OpenDashIcons.Search, contentDescription = null, tint = scheme.onPrimary, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Text("Where to", color = scheme.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.Medium, fontFamily = GeistFamily)
        }

        SectionLabel("Saved places")
        if (saved.isEmpty()) {
            Text(
                "Search for a place or share one from Google Maps, then tap Save place",
                color = scheme.onSurfaceVariant, fontSize = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainer)
                    .padding(20.dp),
            )
        } else {
            saved.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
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
                "Rides are recorded on their own while the dash is connected",
                color = scheme.onSurfaceVariant, fontSize = 16.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainer)
                    .padding(20.dp),
            )
        } else {
            val last = rides.first()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainer)
                    .clickable(role = Role.Button) { onNavigate("rides") }
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(formatRideDate(last.startMs), color = scheme.onSurface, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    Text(
                        "${formatRideDuration(last.durationSec)} · ${rides.size} rides, %.0f km in all".format(rides.sumOf { it.distanceKm }),
                        color = scheme.onSurfaceVariant, fontSize = 15.sp, modifier = Modifier.padding(top = 2.dp),
                    )
                }
                Text("%.1f km".format(last.distanceKm), color = scheme.onSurface, fontSize = 20.sp, fontFamily = GeistMonoFamily)
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 15.sp,
        fontWeight = FontWeight.Medium, modifier = Modifier.padding(start = 4.dp, top = 8.dp),
    )
}

@Composable
private fun PlaceTile(loc: SavedLocation, modifier: Modifier, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(16.dp),
    ) {
        Icon(OpenDashIcons.LocationPin, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(24.dp))
        Text(loc.name, color = scheme.onSurface, fontSize = 17.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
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

/**
 * The tell-tale lamp: the one amber thing on the phone, lit only while the dash is live,
 * like an indicator on the bike's own cluster. Half lit while connecting, dark when off.
 */
@Composable
fun TellTale(lit: Boolean, dim: Boolean = false, modifier: Modifier = Modifier) {
    val color = when {
        lit -> Gold
        dim -> Gold.copy(alpha = 0.45f)
        else -> Surf3
    }
    Box(
        modifier
            .size(12.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, if (lit || dim) Color.Transparent else Line3, CircleShape),
    )
}
