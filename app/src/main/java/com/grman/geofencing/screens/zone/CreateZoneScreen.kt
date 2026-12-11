package com.grman.geofencing.screens.zone

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.data.zone.defaultZoneTypeStyle
import com.grman.geofencing.items.common.AppButton
import com.grman.geofencing.items.zone.*
import com.grman.geofencing.ui.theme.GeoFencingTheme
import com.grman.geofencing.viewmodels.zone.CreateZoneViewModel
import com.grman.geofencing.data.zone.readPhoto
import com.grman.geofencing.data.zone.zoneTypeStyles
import androidx.compose.ui.res.stringResource
import com.grman.geofencing.R

@Composable
fun CreateZoneScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onPublishSuccess: () -> Unit = {},
    lat: Double = 0.0,
    lng: Double = 0.0,
    viewModel: CreateZoneViewModel = viewModel()
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
    ) {

        val context = LocalContext.current // pour read photo

        LaunchedEffect(lat, lng) {
            viewModel.latitude = lat.toString()
            viewModel.longitude = lng.toString()
        }

        // Photo picker (rememberLauncherForActivityResult -> lancer activité photo picker; besoin du résultat pour les photos en List<Uri>)
        // 2+ photo restantes -> PickMultipleVisualMedia
        val multiPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickMultipleVisualMedia(
                maxItems = maxOf(viewModel.remainingPhotos, 2) // si en dessous de 2 ça crash donc sécu ici, maxItems = nbr de photos possible de selectionner
            )
        ) { uris ->
            viewModel.addPhotos(uris)
        }

        // Une photo restante -> PickVisualMedia
        val singlePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let { viewModel.addPhotos(listOf(it)) }
        }

        Spacer(Modifier.height(16.dp))

        // Header
        CreateZoneHeader(
            onBackClick = onBackClick
        )

        // Scrollable column
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {

            Spacer(Modifier.height(20.dp))

            // Aperçu carte + rayon (si pos)
            val lat = viewModel.latitude.toDoubleOrNull()
            val lng = viewModel.longitude.toDoubleOrNull()

            if (lat != null && lng != null) {

                // Preview de la map avec zone qui prend 70%
                ZoneMapPreview(
                    latitude = lat,
                    longitude = lng,
                    radius = viewModel.radius,
                    color = zoneTypeStyles.firstOrNull { it.type == viewModel.selectedType }?.color
                        ?: defaultZoneTypeStyle.color
                )

                Spacer(Modifier.height(8.dp))

                // Coordonnées
                ZoneCoordinatesText(latitude = lat, longitude = lng)

                Spacer(Modifier.height(8.dp))

                // Slider de rayon
                ZoneRadiusSlider(
                    radius = viewModel.radius,
                    minRadius = viewModel.minRadius,
                    maxRadius = viewModel.maxRadius,
                    step = viewModel.radiusStep,
                    onRadiusChange = viewModel::updateRadius
                )
            }

            Spacer(Modifier.height(24.dp))

            // Titre de lieu
            ZoneSectionLabel(stringResource(R.string.create_zone_type_label))

            Spacer(Modifier.height(6.dp))

            // Selection des types
            ZoneTypeSelector(
                selectedType = viewModel.selectedType,
                onTypeSelected = viewModel::updateType
            )

            Spacer(Modifier.height(20.dp))

            // Nom
            ZoneFormField(
                label = stringResource(R.string.create_zone_name_label),
                placeholder = stringResource(R.string.create_zone_name_placeholder),
                value = viewModel.zoneName,
                onValueChange = viewModel::updateName,
                singleLine = true
            )

            Spacer(Modifier.height(20.dp))

            // Description
            ZoneFormField(
                label = stringResource(R.string.create_zone_description_label),
                placeholder = stringResource(R.string.create_zone_description_placeholder),
                value = viewModel.description,
                onValueChange = viewModel::updateDescription,
                singleLine = false,
                maxLength = viewModel.descriptionMaxLength
            )

            Spacer(Modifier.height(24.dp))

            // Photos
            ZonePhotosCard(
                photos = viewModel.photoUris,
                maxPhotos = viewModel.maxPhotos,
                onAddClick = {
                    val request = PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    if (viewModel.remainingPhotos > 1) multiPicker.launch(request) else singlePicker.launch(request) // choix entre multi et single
                },
                onRemoveClick = viewModel::removePhoto
            )

            Spacer(Modifier.height(16.dp))

            // Erreur
            viewModel.errorMessage?.let { error ->
                ZoneErrorMessage(error)
            }

            Spacer(Modifier.height(24.dp))
        }

        // Publish btn
        AppButton(
            text = stringResource(R.string.create_zone_publish),
            onClick = {
                viewModel.publish(
                    readPhoto = { uri -> context.contentResolver.readPhoto(uri) },
                    onSuccess = onPublishSuccess
                )
            },
            enabled = !viewModel.isLoading &&
                    viewModel.zoneName.isNotBlank() &&
                    viewModel.description.isNotBlank(),
            loading = viewModel.isLoading
        )

        Spacer(Modifier.height(24.dp))
    }
}


@Preview(showBackground = true, backgroundColor = 0xFF0A171C)
@Composable
fun CreateZoneScreenPreview() {
    val fakeRepo = object : ZoneRepository {
        override suspend fun createZone(zone: NewZoneData, photos: List<PhotoData>) {}
        override suspend fun getZones() : List<ZoneData> = TODO()
        override suspend fun getZone(id: String): ZoneData = TODO()
    }


    GeoFencingTheme {
        CreateZoneScreen(viewModel = CreateZoneViewModel(fakeRepo))
    }
}