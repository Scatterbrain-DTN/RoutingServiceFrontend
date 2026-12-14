package net.ballmerlabs.scatterroutingservice.ui.apps

import android.graphics.Mesh
import android.util.Log
import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavController
import cash.z.ecc.android.bip39.Mnemonics
import com.polidea.rxandroidble2.RxBleDevice
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import net.ballmerlabs.scatterbrainsdk.ConnectedDevice
import net.ballmerlabs.scatterbrainsdk.MeshtasticConnectionConfig
import net.ballmerlabs.scatterbrainsdk.MeshtasticMode
import net.ballmerlabs.scatterroutingservice.R
import net.ballmerlabs.scatterroutingservice.RoutingServiceViewModel
import net.ballmerlabs.scatterroutingservice.ui.ImmutableApps
import net.ballmerlabs.scatterroutingservice.ui.SbCard
import net.ballmerlabs.scatterroutingservice.ui.SbSettingsList
import net.ballmerlabs.uscatterbrain.dataStore
import net.ballmerlabs.uscatterbrain.network.LibsodiumInterface
import net.ballmerlabs.uscatterbrain.network.b64
import net.ballmerlabs.uscatterbrain.network.desktop.DesktopAddrs
import net.ballmerlabs.uscatterbrain.network.desktop.DesktopPower
import java.net.Inet4Address
import java.net.Inet6Address
import java.util.Date
import kotlin.math.absoluteValue
import kotlin.random.Random

fun sbName(): String {
    val i = Random(Date().time).nextInt().absoluteValue % 1024
    return "sb$i"
}

@Composable
fun PairingRequestDialog(navController: NavController) {
    val scope = rememberCoroutineScope()
    val model: RoutingServiceViewModel = hiltViewModel()
    val appName = navController.currentBackStackEntry?.arguments?.getString("name")
    val fingeprint = navController.currentBackStackEntry?.arguments?.getString("fingerprint")
    val id = if (fingeprint != null) LibsodiumInterface.base64decUrl(fingeprint) else null
    val coin =
        if (id != null) Mnemonics.MnemonicCode(id).words.joinToString { v -> String(v) } else null
    Surface(
        modifier = Modifier
            .background(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.background
            )
            .padding(4.dp)
    ) {

        Column {
            Text(text = "Pairing request from $appName\n\n$coin")
            Row {
                Button(onClick = {
                    navController.popBackStack()
                    scope.launch {
                        if (id != null)
                            model.repository.authorizeDesktop(id, true)
                    }
                }) {
                    Text(text = "Accept")
                }
                Button(onClick = {
                    navController.popBackStack()
                    scope.launch {
                        if (id != null)
                            model.repository.authorizeDesktop(id, false)
                    }
                }) {
                    Text(text = "Deny")
                }
            }

        }
    }
}


@Composable
fun AppCard(desktop: Boolean, name: String, ident: String?, modifier: Modifier = Modifier) {
    var menuState by remember {
        mutableStateOf(false)
    }
    val scope = rememberCoroutineScope()
    val model: RoutingServiceViewModel = hiltViewModel()
    val color =
        if (desktop) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.secondaryContainer
    SbCard(modifier = modifier, padding = 8.dp, color = color) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                if (desktop) {
                    Text(text = "Key fingerprint:\n$ident")
                } else {
                    Text(text = "Package name:\n$ident")
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {

                if (desktop)
                    Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(text = "Desktop")
                    }
                else
                    Badge(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest) {
                        Text(text = "Mobile")
                    }

                Box {
                    Image(
                        modifier = Modifier.clickable { menuState = true },
                        painter = painterResource(id = R.drawable.ic_baseline_menu_24),
                        contentDescription = "Menu",
                    )

                    if (ident != null) {
                        DropdownMenu(
                            expanded = menuState,
                            onDismissRequest = { menuState = false }) {
                            DropdownMenuItem(text = {
                                Text(
                                    text = "Delete",
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }, onClick = {
                                scope.launch(Dispatchers.Default) {
                                    Log.v("debug", "delete app ui ")
                                    if (desktop) {
                                        model.repository.deleteDesktopApp(ident.b64())
                                    } else {
                                        model.repository.deleteAndroidApp(ident)
                                    }
                                }
                            })
                        }
                    }

                }
            }
        }
    }
}

@Composable
fun AppsList(modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    val model: RoutingServiceViewModel = hiltViewModel()
    val apps by model.desktopObserver.appsList.observeAsState(ImmutableApps())
    val ctx = LocalContext.current

    Column {
        LazyColumn(
            modifier = modifier.height(100.dp),
            state = state,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (app in apps.mobile.filter { v -> v.id != ctx.packageName }) {
                Log.v("debug", "recompose app ${app.id}")
                item {
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .height(IntrinsicSize.Min),
                        name = app.name,
                        ident = app.id,
                        desktop = false
                    )
                }
            }

            for (app in apps.desktop) {
                Log.v("debug", "recompose app ${app.name}")
                item {
                    AppCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 64.dp)
                            .height(IntrinsicSize.Min),
                        name = app.name,
                        ident = app.remoteFingerprint.b64(),
                        desktop = true
                    )
                }
            }
        }
    }
}

@Composable
fun MeshtasticSettings(modifier: Modifier = Modifier) {
    val context = LocalContext.current


    val routingServiceViewModel: RoutingServiceViewModel = hiltViewModel()
    val settingsEnable = stringResource(R.string.pref_meshtastic)
    val meshtasticMode = stringResource(R.string.pref_meshtastic_mode)
    val opts = stringArrayResource(R.array.meshtastic_options)
    val modes = stringArrayResource(R.array.meshtastic_modes)
    val descriptions = stringArrayResource(R.array.meshtastic_descriptions)
    val prefs = context.dataStore
    val scope = rememberCoroutineScope()
    val connectUpdates by routingServiceViewModel.repository.observeRouterData().observeAsState()
    val enabled by remember {
        prefs.data.map { pref ->
            pref[stringPreferencesKey(settingsEnable)] ?: opts[1]
        }
    }
        .collectAsState(opts[1])
    val mode by remember {
        prefs.data.map { pref ->
            pref[stringPreferencesKey(meshtasticMode)] ?: modes[0]
        }
    }
        .collectAsState(modes[0])

    var connectedDevices by remember { mutableStateOf<List<ConnectedDevice>>(listOf()) }

    LaunchedEffect(connectUpdates) {
        try {
            val devices = routingServiceViewModel.repository.getConnectedDevices()
            connectedDevices = devices
        } catch (exc: Exception) {
            Log.e("debug", "failed to get connected devices: $exc")
            connectedDevices = listOf()
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Connected devices:", style = MaterialTheme.typography.titleMedium)
        if (connectedDevices.isEmpty()) {
            Text("No connected devices")
        }
        for ((name, _, _, state) in connectedDevices) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier
                    .padding(8.dp)
                    .fillMaxWidth()) {
                    Text("Device: $name", style = MaterialTheme.typography.titleMedium)
                  Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceBetween,
                      modifier = Modifier.fillMaxWidth()
                  ) {
                      Badge { Text(state.humanReadableName(), color = Color(state.color())) }
                      Column() {
                          ElevatedButton(onClick = {
                              scope.launch(Dispatchers.IO) {
                                  try {
                                      routingServiceViewModel.repository.syncMeshtastic()
                                  } catch (exc: Exception) {
                                      Log.e("debug", "failed to send: $exc")
                                      Toast.makeText(context, "Failed to sync: $exc", Toast.LENGTH_SHORT).show()
                                  }
                              }
                          }) {
                              Text("Manual sync")
                          }
                          TextButton(onClick = {
                              scope.launch(Dispatchers.IO) {
                                  try {
                                      routingServiceViewModel.repository.disconnectMeshtastic()
                                  } catch (exc: Exception) {
                                      Log.e("debug", "failed to disconnect: $exc")
                                  }
                              }
                          }) {
                              Text("Disconnect")
                          }
                      }
                  }
                }
            }
        }

    }
    HorizontalDivider()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Message handling", style = MaterialTheme.typography.titleMedium)
        for ((option, desc) in opts.zip(descriptions)) {
            Row(
                modifier = Modifier.selectable(
                    selected = enabled == option,
                    onClick = {
                        scope.launch {
                            prefs.edit { prefs ->
                                if (option != "disabled") {
//                                    if (routingServiceViewModel.repository.startMeshtastic(
//                                            MeshtasticConnectionConfig(
//                                                mode = MeshtasticMode.BLUETOOTH
//                                            )
//                                        )) {
                                    prefs[stringPreferencesKey(settingsEnable)] = option
//                                    }
                                } else {
                                    prefs[stringPreferencesKey(settingsEnable)] = option
                                }
                            }
                        }
                    },
                    role = Role.RadioButton
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = enabled == option,
                    onClick = null,
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }

        Text("Connection mode", style = MaterialTheme.typography.titleMedium)
        for (option in modes) {
            Row(
                modifier = Modifier.selectable(
                    selected = mode == option,
                    onClick = {
                        scope.launch {
                            prefs.edit { prefs ->
                                prefs[stringPreferencesKey(meshtasticMode)] = option
                            }
                        }
                    },
                    role = Role.RadioButton
                ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = mode == option,
                    onClick = null,
                )
                Text(
                    text = option,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
        }
        HorizontalDivider()
        if (mode == "ble") {
            MeshtasticModeBle()
        } else {
            TcpConnectMode()
        }
    }
}


@Composable
fun TcpConnectMode(modifier: Modifier = Modifier) {
    val controller = rememberTextFieldState()
    val viewModel: RoutingServiceViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val url = controller.text.isEmpty() || Patterns.WEB_URL.matcher(controller.text.toString()).matches()
    Row(modifier = modifier) {
        OutlinedTextField(
            state = controller,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            placeholder = { Text("127.0.0.1:4403") },
            supportingText = {
                if (!url) {
                    Text("Please enter a valid hostname")
                }
            },
        )

        Button(onClick = {
            scope.launch {
                try {
                    viewModel.repository.startMeshtastic(
                        MeshtasticConnectionConfig(
                            mode = MeshtasticMode.TCP,
                            connection = controller.text.toString()
                        )
                    )
                } catch (exc: Exception) {
                    exc.printStackTrace()
                    Toast.makeText(ctx, "Failed to connect: $exc", Toast.LENGTH_LONG).show()
                }
            }
        }) { Text("Connect") }
    }
}


@Composable
fun BleDevice(device: RxBleDevice, modifier: Modifier = Modifier) {
    val viewModel: RoutingServiceViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { context.dataStore }
    Row(modifier
        .background(color = MaterialTheme.colorScheme.secondary, shape = RoundedCornerShape(16.dp))
        .fillMaxWidth()
        .padding(8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Column {
            Text(device.name ?: "N/A", color = MaterialTheme.colorScheme.onSecondary)
            Text(device.macAddress, color = MaterialTheme.colorScheme.onSecondary)
        }
        TextButton(onClick = {
            scope.launch {
                try {
                    prefs.edit { p ->
                        p[stringPreferencesKey("blemac")] = device.macAddress
                    }
                    viewModel.repository.startMeshtastic(
                        MeshtasticConnectionConfig(
                            mode = MeshtasticMode.BLUETOOTH,
                            connection = device.macAddress
                        )
                    )
                } catch (exc: Exception) {
                    exc.printStackTrace()
                    Log.e("debug", "failed to connect: $exc")
                    Toast.makeText(context, "Failed to connect: $exc", Toast.LENGTH_LONG).show()
                }
            }
        }) { Text("Connect") }
    }
}

@Composable
fun MeshtasticModeBle(modifier: Modifier = Modifier) {
    val viewModel: RoutingServiceViewModel = hiltViewModel()
    val devices by viewModel.bleScan(LocalContext.current).observeAsState()
    if (devices?.isEmpty()?:true) {
        Text("No meshtastic devices available", style = MaterialTheme.typography.titleMedium)
    } else {
        Text("${devices?.size} Meshtastic devices available", style = MaterialTheme.typography.titleMedium)
        Column(modifier = modifier
            .heightIn(max = 200.dp)
            .verticalScroll(rememberScrollState())) {
            for (device in devices ?: listOf()) {
                BleDevice(device)
            }
        }
    }
}


@Composable
fun ToggleView(modifier: Modifier = Modifier) {
    val model: RoutingServiceViewModel = hiltViewModel()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val prefs = remember { context.dataStore }
    val switchState by model.desktopObserver.desktopPower.observeAsState()
    val connectivity by model.desktopObserver.connectivityState.observeAsState(
        DesktopAddrs(
            persistentListOf()
        )
    )
    var name by remember { mutableStateOf("") }


    LaunchedEffect(true) {
        prefs.edit { p ->
            val n =
                p[stringPreferencesKey(context.getString(R.string.pref_desktop_name))] ?: sbName()
            name = n
        }
    }

    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextField(
                modifier = Modifier.weight(1F),
                value = name,
                onValueChange = { v ->
                    name = v
                }
            )
            Switch(checked = switchState == DesktopPower.ENABLED, onCheckedChange = { checked ->
                scope.launch {
                    prefs.edit { prefs ->
                        prefs[stringPreferencesKey(
                            context.getString(R.string.pref_desktop_name)
                        )] = name

                        prefs[booleanPreferencesKey(
                            context.getString(R.string.pref_desktop)
                        )] = checked

                    }
                    if (checked)
                        model.repository.startDesktopApi(name)
                    else
                        model.repository.stopDesktopApi()
                }
            })
        }

        if (connectivity.addrs.isNotEmpty()) {
            val hostnames = connectivity.addrs.map { v ->
                val addr = if (v.ipv6)
                    Inet6Address.getByAddress(v.addr)
                else
                    Inet4Address.getByAddress(v.addr)

                "${addr.hostAddress}:${v.port}"
            }.joinToString(separator = "\n")

            Text(text = "Current hostnames:\n$hostnames")
        }
    }
}

@Composable
fun AppsView(modifier: Modifier = Modifier) {
    var items = SbSettingsList(titleStyle = MaterialTheme.typography.headlineSmall)
        .item("Desktop settings") {
            ToggleView(modifier = Modifier.fillMaxWidth())
        }

    items = items.item("Meshtastic settings") {
        MeshtasticSettings(modifier = Modifier.fillMaxWidth())
    }

    items.item("Connected apps") {
        AppsList(modifier = Modifier.fillMaxWidth())
    }.Display(modifier = modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState()))

}