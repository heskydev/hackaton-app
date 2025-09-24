package com.arraycorp.hproject

import android.Manifest
import android.app.ProgressDialog
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.minew.beaconplus.sdk.MTCentralManager
import com.minew.beaconplus.sdk.enums.BluetoothState
import com.minew.beaconplus.sdk.interfaces.MTCentralManagerListener
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory


class MainActivity : AppCompatActivity() {
    lateinit private var api: ApiService
    lateinit private var mtCentralManager: MTCentralManager

    // TODO deprecated
    private var mpDialog: ProgressDialog? = null

    val REQUEST_ENABLE_BT: Int = 2
    val PERMISSION_COARSE_LOCATION = 122

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initManager()
        checkBluetooth()
        initAPI()
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    fun initManager() {
        mtCentralManager = MTCentralManager.getInstance(this)
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    fun checkBluetooth() {
        val bluetoothState = mtCentralManager.getBluetoothState(this)
        when(bluetoothState) {
            BluetoothState.BluetoothStatePowerOn -> TODO()
            BluetoothState.BluetoothStatePowerOff -> {
                this.showBLEDialog()
            }
            BluetoothState.BluetoothStateNotSupported -> {
                Toast.makeText(this, "BLE not supported", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    fun initListener() {
        mtCentralManager.setMTCentralManagerListener(MTCentralManagerListener { peripherals ->
            for (peripheral in peripherals) {
                val frameHandler = peripheral.mMTFrameHandler
                val mac = frameHandler.mac
                val name = frameHandler.name
                val battery = frameHandler.battery
                val rssi = frameHandler.rssi
                val event = Event(name, mac, battery, rssi)
                // TODO check if the device was previously scanned
                // TODO Send the event via the endpoint
                api.postEvent(event).enqueue(object: Callback<EventResponse>{
                    override fun onResponse(
                        call: Call<EventResponse>,
                        response: Response<EventResponse>
                    ) {
                        TODO("Not yet implemented")
                    }

                    override fun onFailure(call: Call<EventResponse>, t: Throwable) {
                        TODO("Not yet implemented")
                    }
                })
            }
        })
    }

    override fun onResume() {
        super.onResume()
        initListener()
    }

    override fun onPause() {
        mtCentralManager.stopScan()
        super.onPause()
    }

    protected fun dialogshow() {
        mpDialog = ProgressDialog(this@MainActivity)
        with(mpDialog!!) {
            setProgressStyle(ProgressDialog.STYLE_SPINNER)
            setTitle(null)
            setIcon(null)
            setCancelable(true) //
            setOnCancelListener {  }
            setCanceledOnTouchOutside(false)
        }
    }

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    private fun showBLEDialog() {
        val enableIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
        startActivityForResult(enableIntent, REQUEST_ENABLE_BT)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        when (requestCode) {
            REQUEST_ENABLE_BT -> mtCentralManager.startScan()
        }
    }

    private fun initAPI() {
        api = Retrofit.Builder()
            .baseUrl("https://rayloader-apim-dev-rs5dpi63.azure-api.net")
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(ApiService::class.java)
    }

}