package dev.tachyon.sentinel.system

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dev.tachyon.sentinel.data.Gear

/** Whether Sentinel may see what Bluetooth gear is connected; Android 12 and later ask for it. */
fun bluetoothAllowed(ctx: Context) = Build.VERSION.SDK_INT < 31 || ctx.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

/**
 * The paired devices connected now, with the battery each reports; null without Bluetooth access.
 * Android keeps "connected" and the battery level to itself, so both are read the way the system's own Bluetooth page does,
 * and a phone that refuses simply shows no battery.
 */
@SuppressLint("MissingPermission")
fun connectedGear(ctx: Context): List<Gear>? {
    if (!bluetoothAllowed(ctx)) return null
    val adapter = ctx.getSystemService(BluetoothManager::class.java)?.adapter ?: return emptyList()
    return runCatching {
        adapter.bondedDevices.orEmpty().filter(::isConnected).map { d -> Gear(d.name ?: d.address, battery(d)) }
    }.getOrDefault(emptyList())
}

private fun isConnected(d: BluetoothDevice) = runCatching { d.javaClass.getMethod("isConnected").invoke(d) as Boolean }.getOrDefault(false)
private fun battery(d: BluetoothDevice) = runCatching { (d.javaClass.getMethod("getBatteryLevel").invoke(d) as Int).takeIf { it in 0..100 } }.getOrNull()
