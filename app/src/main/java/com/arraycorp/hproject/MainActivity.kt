package com.arraycorp.hproject

import android.Manifest
import android.app.ProgressDialog
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.annotation.RequiresApi
import androidx.annotation.RequiresPermission
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.minew.beaconplus.sdk.MTCentralManager
import com.minew.beaconplus.sdk.enums.BluetoothState
import com.minew.beaconplus.sdk.interfaces.MTCentralManagerListener
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.time.Instant


class MainActivity : AppCompatActivity() {
    lateinit private var fusedLocationClient: FusedLocationProviderClient
    lateinit private var api: ApiService
    lateinit private var mtCentralManager: MTCentralManager

    // TODO deprecated
    private var mpDialog: ProgressDialog? = null

    val REQUEST_ENABLE_BT: Int = 2
    val PERMISSION_LOCATION = 122

    @RequiresPermission(Manifest.permission.BLUETOOTH_CONNECT)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initManager()
        checkBluetooth()
        initAPI()
        //initLocation()
        //requestLocationPermissions()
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
            BluetoothState.BluetoothStatePowerOn -> {

            }
            BluetoothState.BluetoothStatePowerOff -> {
                this.showBLEDialog()
            }
            BluetoothState.BluetoothStateNotSupported -> {
                Toast.makeText(this, "BLE not supported", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    fun initListener() {
        mtCentralManager.setMTCentralManagerListener(MTCentralManagerListener { peripherals ->
            for (peripheral in peripherals) {
                val frameHandler = peripheral.mMTFrameHandler
                val mac = frameHandler.mac
                val name = frameHandler.name
                val battery = frameHandler.battery
                val rssi = frameHandler.rssi
                val event = Event(name, mac, battery, rssi, Instant.now())
                // TODO check if the device was previously scanned
                // TODO Send the event via the endpoint
                api.postEvent(event).enqueue(object: Callback<EventResponse>{
                    override fun onResponse(
                        call: Call<EventResponse>,
                        response: Response<EventResponse>
                    ) {
                        Log.e("api", "Response is received")
                    }

                    override fun onFailure(call: Call<EventResponse>, t: Throwable) {
                        Log.e("api", "Call failed")
                    }
                })
            }
        })
    }

    private fun initPermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION),
                PERMISSION_LOCATION
            )
        }else {
            Log.e("activity", "initPermission");
            mtCentralManager.startScan()
        }
    }

    @RequiresApi(Build.VERSION_CODES.O)
    override fun onResume() {
        initListener()
        super.onResume()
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

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == PERMISSION_LOCATION) {
            if (ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_FINE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED || ActivityCompat.checkSelfPermission(
                    this,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                // TODO: Consider calling
                //    ActivityCompat#requestPermissions
                // here to request the missing permissions, and then overriding
                //   public void onRequestPermissionsResult(int requestCode, String[] permissions,
                //                                          int[] grantResults)
                // to handle the case where the user grants the permission. See the documentation
                // for ActivityCompat#requestPermissions for more details.
                return
            }
            getLastKnownLocation()
            startLocationUpdates()
        }
    }

    // location stuff

    fun initLocation() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
    }
    private fun requestLocationPermissions() {

    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun getLastKnownLocation() {
        fusedLocationClient.lastLocation
            .addOnCompleteListener { task ->
                if (task.isSuccessful && task.result != null) {
                    val location = task.result
                    // Update UI with location data
                } else {
                    // Handle the case where location is null
                }
            }
    }

    @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(LocationRequest.Builder.IMPLICIT_MIN_UPDATE_INTERVAL)
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setIntervalMillis(10000).build()

        val locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                for (location in locationResult.locations) {
                    // TODO location
                    // binding.currentLocationTextView.text = "Current location: ${location.latitude}, ${location.longitude}"
                }
            }
        }

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            locationCallback,
            Looper.getMainLooper()
        )
    }

    // API Stuff
    private fun initAPI() {
        api = Retrofit.Builder()
            .baseUrl("https://rayloader-apim-dev-rs5dpi63.azure-api.net/")
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(ApiService::class.java)
    }

    override fun onDestroy() {
        //fusedLocationClient.loca
        super.onDestroy()
    }

}