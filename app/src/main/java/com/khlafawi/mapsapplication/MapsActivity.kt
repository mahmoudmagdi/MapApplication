package com.khlafawi.mapsapplication

import android.Manifest
import android.content.pm.PackageManager
import android.content.res.Resources
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.*
import com.khlafawi.mapsapplication.databinding.ActivityMapsBinding
import com.khlafawi.mapsapplication.utils.LocationProvider
import com.khlafawi.mapsapplication.utils.StepsCounter
import java.util.*

class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private val TAG = MapsActivity::class.java.simpleName

    private lateinit var binding: ActivityMapsBinding
    private lateinit var locationProvider: LocationProvider
    private lateinit var stepsCounter: StepsCounter
    private var isUserTracked = false
    private lateinit var mMap: GoogleMap

    // Reused for every update, so the user's own markers stay on the map
    private var routeLine: Polyline? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMapsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Obtain the SupportMapFragment and get notified when the map is ready to be used.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        locationProvider = LocationProvider(this)
        stepsCounter = StepsCounter(this)

        setUpObservers()
    }

    override fun onDestroy() {
        // Never leave the GPS or the step sensor running after the screen is gone
        locationProvider.stopTracking()
        stepsCounter.unloadStepCounter()
        super.onDestroy()
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        addMarkerOnMap(getString(R.string.sydney_marker), SYDNEY)
        addGroundOverlay(R.drawable.android, SYDNEY)
        setMapLongClick()
        setMapStyle()
        enableMyLocation()

        binding.btnStartStop.setOnClickListener {
            if (isUserTracked) stopTracking() else startTracking()
        }
    }

    private fun startTracking() {
        if (!locationProvider.startTracking()) {
            // No permission yet: ask for it, and let the user press start again
            enableMyLocation()
            return
        }

        isUserTracked = true
        binding.btnStartStop.setText(R.string.stop_label)
        startTimer()
        stepsCounter.setupStepsCounter()
    }

    private fun stopTracking() {
        isUserTracked = false
        binding.btnStartStop.setText(R.string.start_label)
        stopTimer()
        locationProvider.stopTracking()
        stepsCounter.unloadStepCounter()
    }

    override fun onOptionsItemSelected(item: MenuItem) = when (item.itemId) {

        // Change the map type based on the user's selection.
        R.id.normal_map -> {
            mMap.mapType = GoogleMap.MAP_TYPE_NORMAL
            true
        }

        R.id.hybrid_map -> {
            mMap.mapType = GoogleMap.MAP_TYPE_HYBRID
            true
        }

        R.id.satellite_map -> {
            mMap.mapType = GoogleMap.MAP_TYPE_SATELLITE
            true
        }

        R.id.terrain_map -> {
            mMap.mapType = GoogleMap.MAP_TYPE_TERRAIN
            true
        }

        else -> super.onOptionsItemSelected(item)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        val inflater = menuInflater
        inflater.inflate(R.menu.map_options_menu, menu)
        return true
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Check if location permissions are granted and if so enable the
        // location data layer.
        if (requestCode == REQUEST_LOCATION_PERMISSION) {
            if (grantResults.isNotEmpty() && (grantResults[0] == PackageManager.PERMISSION_GRANTED)) {
                enableMyLocation()
            }
        }

        if (requestCode == REQUEST_ACTIVITY_RECOGNITION_PERMISSION) {
            val granted =
                grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED

            // The user may have stopped tracking while the dialog was open
            if (granted && isUserTracked) {
                stepsCounter.setupStepsCounter()
            }
        }
    }

    private fun addMarkerOnMap(
        title: String,
        latLng: LatLng,
        moveCamera: Boolean = true,
        zoomLevel: Float = 12.0f
    ) {

        // Add a marker and move the camera
        val options = MarkerOptions()
        options.position(latLng)
        options.title(title)

        mMap.addMarker(options)

        if (moveCamera) {
            val cameraUpdate = CameraUpdateFactory.newLatLngZoom(latLng, zoomLevel)
            mMap.moveCamera(cameraUpdate)
        }
    }

    private fun setMapLongClick() {
        mMap.setOnMapLongClickListener { latLng ->

            // A Snippet is Additional text that's displayed below the title.
            val snippet = String.format(
                Locale.getDefault(),
                "Lat: %1$.5f, Long: %2$.5f",
                latLng.latitude,
                latLng.longitude
            )

            mMap.addMarker(
                MarkerOptions()
                    .position(latLng)
                    .title(getString(R.string.dropped_pin))
                    .snippet(snippet)
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE))
            )
        }
    }

    private fun setMapStyle() {
        try {

            // Customize the styling of the base map using a JSON object defined
            // in a raw resource file.
            val success = mMap.setMapStyle(
                MapStyleOptions.loadRawResourceStyle(
                    this,
                    R.raw.map_style
                )
            )

            if (!success) {
                Log.e(TAG, "Style parsing failed.")
            }
        } catch (e: Resources.NotFoundException) {
            Log.e(TAG, "Can't find style. Error: ", e)
        }
    }

    private fun addGroundOverlay(drawableRes: Int, latLng: LatLng) {
        val overlaySize = 100f
        val androidOverlay = GroundOverlayOptions()
            .image(BitmapDescriptorFactory.fromResource(drawableRes))
            .position(latLng, overlaySize)

        mMap.addGroundOverlay(androidOverlay)
    }

    private fun setUpObservers() {
        locationProvider.liveRoute.observe(this) { points -> drawRoute(points) }

        locationProvider.liveLocation.observe(this) { currentLocation ->
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, TRACKING_ZOOM))
        }

        locationProvider.liveDistance.observe(this) { distance ->
            binding.txtDistance.text = getString(R.string.distance_value, distance)
        }

        stepsCounter.liveSteps.observe(this) { steps ->
            binding.txtSteps.text = steps.toString()
        }
    }

    private fun drawRoute(points: List<LatLng>) {
        val line = routeLine ?: mMap.addPolyline(
            PolylineOptions().color(getColor(R.color.purple_500))
        ).also { routeLine = it }

        line.points = points
    }

    private fun startTimer() {
        binding.txtTime.base = SystemClock.elapsedRealtime()
        binding.txtTime.start()
    }

    private fun stopTimer() {
        binding.txtTime.stop()
    }

    private fun enableMyLocation() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            // get the user's current location
            mMap.isMyLocationEnabled = true
        } else {
            ActivityCompat.requestPermissions(
                this,
                // Android 12+ ignores a request for the precise location on its own
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ),
                REQUEST_LOCATION_PERMISSION
            )
        }
    }

    companion object {
        private val SYDNEY = LatLng(-34.0, 151.0)
        private const val TRACKING_ZOOM = 16f

        const val REQUEST_LOCATION_PERMISSION = 1
        const val REQUEST_ACTIVITY_RECOGNITION_PERMISSION = 2
    }
}
