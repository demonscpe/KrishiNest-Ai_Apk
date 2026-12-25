package com.krishinest_ai.ui.nursery.batches

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.krishinest_ai.data.NurseryBatch
import com.krishinest_ai.data.NurseryHomeState
import com.krishinest_ai.data.NurseryShed
import com.krishinest_ai.ui.nursery.NurseryViewModel

private sealed class BatchesSubRoute {
    data object Main : BatchesSubRoute()
    data class SpaceDetail(val shedId: String) : BatchesSubRoute()
    data class SpaceEditor(val shedId: String?) : BatchesSubRoute()
    data class BatchDetail(val batchId: String) : BatchesSubRoute()
    data class BatchEditor(val batchId: String?, val prefillShedId: String?) : BatchesSubRoute()
    data class Trays(val batchId: String) : BatchesSubRoute()
}

/**
 * Self-contained router inside the Batches tab managing all screens:
 * Main (Spaces | Batches) -> Space Detail -> Space Editor
 *                          -> Batch Detail -> Batch Editor -> Trays -> QR / Small sheets
 */
@Composable
fun BatchesRouteHost(
    state: NurseryHomeState,
    vm: NurseryViewModel,
    defaultContact: String,
    initialBatchId: String? = null,
    openTraysForBatchId: String? = null,
    navTrigger: Int = 0,
    onOpenAlerts: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenQualityTool: () -> Unit,
) {
    var route by remember { mutableStateOf<BatchesSubRoute>(BatchesSubRoute.Main) }
    LaunchedEffect(navTrigger, initialBatchId, openTraysForBatchId) {
        when {
            !openTraysForBatchId.isNullOrBlank() -> route = BatchesSubRoute.Trays(openTraysForBatchId)
            !initialBatchId.isNullOrBlank() -> route = BatchesSubRoute.BatchDetail(initialBatchId)
        }
    }
    var conflict409 by remember { mutableStateOf(false) }
    var showScanTray by rememberSaveable { mutableStateOf(false) }
    var showCsvImport by rememberSaveable { mutableStateOf(false) }
    var spaceEditorError by remember { mutableStateOf<String?>(null) }
    var spaceDetailError by remember { mutableStateOf<String?>(null) }
    var batchActionError by remember { mutableStateOf<String?>(null) }
    var batchEditorError by remember { mutableStateOf<String?>(null) }
    val spaceSaving by vm.spaceSaving.collectAsState()
    val batchSaving by vm.batchSaving.collectAsState()
    val updatingBatchId by vm.updatingBatchId.collectAsState()

    val realSheds = state.sheds.filter { !it.isSample }
    val realBatches = state.batches.filter { !it.isSample }
    val listedBatchIds = remember(state.listings) {
        state.listings.filter { it.published && it.plantCount > 0 }.map { it.batchId }.toSet()
    }

    BackHandler(enabled = route != BatchesSubRoute.Main && !spaceSaving && !batchSaving) {
        spaceEditorError = null
        spaceDetailError = null
        batchActionError = null
        batchEditorError = null
        conflict409 = false
        route = when (val cur = route) {
            is BatchesSubRoute.Trays -> BatchesSubRoute.BatchDetail(cur.batchId)
            is BatchesSubRoute.BatchEditor -> if (cur.batchId != null) BatchesSubRoute.BatchDetail(cur.batchId) else BatchesSubRoute.Main
            else -> BatchesSubRoute.Main
        }
    }

    when (val r = route) {
        is BatchesSubRoute.Main -> {
            BatchesMainScreen(
                state = state,
                updatingBatchId = updatingBatchId,
                actionError = batchActionError,
                onDismissError = { batchActionError = null },
                onQuickStageAdvance = { batch, nextStage ->
                    batchActionError = null
                    vm.updateBatchStageOrStatus(
                        batch = batch,
                        newStage = nextStage,
                        onError = { batchActionError = it },
                        onConflict409 = { batchActionError = "Batch changed on another device — refreshed latest state." },
                    )
                },
                onRefresh = { vm.refresh(silent = false) },
                onOpenAlerts = onOpenAlerts,
                onOpenSpaceDetail = { shed ->
                    spaceDetailError = null
                    route = BatchesSubRoute.SpaceDetail(shed.id)
                },
                onOpenSpaceEditor = { shed ->
                    spaceEditorError = null
                    route = BatchesSubRoute.SpaceEditor(shed?.id)
                },
                onOpenBatchDetail = { batch ->
                    batchActionError = null
                    route = BatchesSubRoute.BatchDetail(batch.id)
                },
                onOpenBatchEditor = { shedId ->
                    conflict409 = false
                    batchEditorError = null
                    route = BatchesSubRoute.BatchEditor(null, shedId)
                },
                onOpenCsvImport = { showCsvImport = true },
                onBulkDeleteSpaces = { targets, deleteBatches ->
                    vm.bulkDeleteSheds(targets, realBatches, deleteBatches)
                },
            )
        }

        is BatchesSubRoute.SpaceDetail -> {
            val shed = realSheds.find { it.id == r.shedId }
            if (shed == null) {
                route = BatchesSubRoute.Main
            } else {
                SpaceDetailScreen(
                    shed = shed,
                    batches = realBatches,
                    orders = state.allOrders,
                    listedBatchIds = listedBatchIds,
                    saving = spaceSaving,
                    actionError = spaceDetailError,
                    isOnline = state.isOnline,
                    onBack = {
                        spaceDetailError = null
                        route = BatchesSubRoute.Main
                    },
                    onEditSpace = {
                        spaceEditorError = null
                        spaceDetailError = null
                        route = BatchesSubRoute.SpaceEditor(shed.id)
                    },
                    onAddBatchInSpace = {
                        conflict409 = false
                        route = BatchesSubRoute.BatchEditor(null, shed.id)
                    },
                    onOpenBatch = { batch -> route = BatchesSubRoute.BatchDetail(batch.id) },
                    onDeleteSpace = { cascade, bIds ->
                        spaceDetailError = null
                        vm.deleteShed(
                            shedId = shed.id,
                            deleteBatches = cascade,
                            expectedBatchIds = bIds,
                            onError = { spaceDetailError = it },
                            onDone = {
                                spaceDetailError = null
                                route = BatchesSubRoute.Main
                            },
                        )
                    },
                )
            }
        }

        is BatchesSubRoute.SpaceEditor -> {
            val existing: NurseryShed? = r.shedId?.let { id -> realSheds.find { it.id == id } }
            val batchesInSpace = existing?.let { s -> realBatches.filter { it.shedId == s.id } }.orEmpty()
            SpaceEditorScreen(
                existing = existing,
                batchesInSpace = batchesInSpace,
                isOnline = state.isOnline,
                saving = spaceSaving,
                serverError = spaceEditorError,
                onClearServerError = { spaceEditorError = null },
                onUploadPhoto = vm::uploadSpaceOrBatchPhoto,
                onBack = {
                    spaceEditorError = null
                    route = if (existing != null) BatchesSubRoute.SpaceDetail(existing.id) else BatchesSubRoute.Main
                },
                onSave = { name, capacity, structureType, sections, photoIds ->
                    spaceEditorError = null
                    if (existing == null) {
                        vm.createShed(
                            name = name,
                            capacity = capacity,
                            structureType = structureType,
                            sections = sections,
                            photoFileIds = photoIds,
                            onError = { spaceEditorError = it },
                            onDone = {
                                spaceEditorError = null
                                route = BatchesSubRoute.Main
                            },
                        )
                    } else {
                        vm.updateShed(
                            shedId = existing.id,
                            name = name,
                            capacity = capacity,
                            structureType = structureType,
                            sections = sections,
                            photoFileIds = photoIds,
                            onError = { spaceEditorError = it },
                            onDone = {
                                spaceEditorError = null
                                route = BatchesSubRoute.SpaceDetail(existing.id)
                            },
                        )
                    }
                },
            )
        }

        is BatchesSubRoute.BatchDetail -> {
            val batch: NurseryBatch? = realBatches.find { it.id == r.batchId }
            if (batch == null) {
                route = BatchesSubRoute.Main
            } else {
                BatchDetailScreen(
                    batch = batch,
                    homeState = state,
                    defaultContact = defaultContact,
                    busy = batchSaving || updatingBatchId == batch.id,
                    actionError = batchActionError,
                    onClearError = { batchActionError = null },
                    onBack = {
                        batchActionError = null
                        route = BatchesSubRoute.Main
                    },
                    onEditBatch = {
                        conflict409 = false
                        batchEditorError = null
                        batchActionError = null
                        route = BatchesSubRoute.BatchEditor(batch.id, batch.shedId)
                    },
                    onOpenTrays = { route = BatchesSubRoute.Trays(batch.id) },
                    onOpenOrders = onOpenOrders,
                    onOpenQualityTool = onOpenQualityTool,
                    onScanTray = { showScanTray = true },
                    onStageChange = { newStage, note ->
                        batchActionError = null
                        vm.updateBatchStageOrStatus(
                            batch = batch,
                            newStage = newStage,
                            noteAppend = note,
                            onError = { batchActionError = it },
                            onConflict409 = { batchActionError = "This batch was updated on another device. Reloaded latest data." },
                        )
                    },
                    onCloseBatch = { reason ->
                        batchActionError = null
                        vm.updateBatchStageOrStatus(
                            batch = batch,
                            newStatus = "closed",
                            noteAppend = "Closed: $reason",
                            onError = { batchActionError = it },
                            onConflict409 = { batchActionError = "This batch was updated on another device. Reloaded latest data." },
                        )
                    },
                    onReopenBatch = {
                        batchActionError = null
                        vm.updateBatchStageOrStatus(
                            batch = batch,
                            newStatus = "active",
                            noteAppend = "Reopened batch",
                            onError = { batchActionError = it },
                            onConflict409 = { batchActionError = "This batch was updated on another device. Reloaded latest data." },
                        )
                    },
                    onDeleteBatch = {
                        batchActionError = null
                        vm.deleteBatch(
                            batchId = batch.id,
                            onError = { batchActionError = it },
                            onDone = { route = BatchesSubRoute.Main },
                        )
                    },
                    onToggleListing = { pub -> vm.toggleListing(batch.id, pub) },
                    onCreateListing = { price, trayPrice, minPlants, contact ->
                        vm.saveMarketplaceListing(batch.id, price, trayPrice, minPlants, contact, published = true) {}
                    },
                    onLoadHistory = vm::loadBatchHistory,
                    onLoadQuality = vm::loadBatchQuality,
                    onFetchPrediction = vm::fetchBatchPrediction,
                    onFetchOrIssuePassport = vm::fetchOrIssuePassport,
                    onRevokePassport = vm::revokeBatchPassport,
                )
            }
        }

        is BatchesSubRoute.BatchEditor -> {
            val existing: NurseryBatch? = r.batchId?.let { id -> realBatches.find { it.id == id } }
            BatchEditorScreen(
                existing = existing,
                prefillShedId = r.prefillShedId,
                sheds = realSheds,
                seeds = state.seeds,
                isOnline = state.isOnline,
                saving = batchSaving,
                serverError = batchEditorError,
                onClearServerError = { batchEditorError = null },
                hasConflict409 = conflict409,
                onReloadLatest = {
                    conflict409 = false
                    batchEditorError = null
                    vm.refresh(silent = false)
                },
                onEstimateGermination = vm::estimateGermination,
                onBack = {
                    conflict409 = false
                    batchEditorError = null
                    route = if (existing != null) BatchesSubRoute.BatchDetail(existing.id) else BatchesSubRoute.Main
                },
                onSave = { batchName, crop, variety, shedId, section, seedLotId, seedQty, germ, plants, trays, perTray, sow, plantD, readyD, seasonal, stage, notes ->
                    batchEditorError = null
                    vm.saveBatchFull(
                        existingId = existing?.id,
                        batchName = batchName,
                        crop = crop,
                        variety = variety,
                        sowingDate = sow,
                        plantingDate = plantD,
                        expectedReadyDate = readyD,
                        seasonalSuitability = seasonal,
                        seedQty = seedQty,
                        germinated = germ,
                        plantCount = plants,
                        trayCount = trays,
                        plantsPerTray = perTray,
                        stage = stage,
                        shedId = shedId,
                        section = section,
                        status = existing?.status ?: "active",
                        seedLotId = seedLotId,
                        photoFileIds = existing?.photoFileIds.orEmpty(),
                        notes = notes,
                        revision = existing?.revision,
                        onError = { batchEditorError = it },
                        onConflict409 = { conflict409 = true },
                        onDone = {
                            conflict409 = false
                            batchEditorError = null
                            route = if (existing != null) BatchesSubRoute.BatchDetail(existing.id) else BatchesSubRoute.Main
                        },
                    )
                },
            )
        }

        is BatchesSubRoute.Trays -> {
            val batch = realBatches.find { it.id == r.batchId }
            if (batch == null) {
                route = BatchesSubRoute.Main
            } else {
                TraysScreen(
                    batch = batch,
                    onBack = { route = BatchesSubRoute.BatchDetail(batch.id) },
                    onScanTray = { showScanTray = true },
                )
            }
        }
    }

    if (showScanTray) {
        ScanTraySheet(
            batches = realBatches,
            onOpenBatch = { b ->
                showScanTray = false
                route = BatchesSubRoute.BatchDetail(b.id)
            },
            onDismiss = { showScanTray = false },
        )
    }

    if (showCsvImport) {
        SeedlingCsvImportSheet(
            existingSpaces = realSheds,
            isOnline = state.isOnline,
            onCreateSpace = vm::createSpaceDirect,
            onUpdateSpace = vm::updateSpaceDirect,
            onCreateBatch = vm::createBatchDirect,
            onCompletedRefresh = { vm.refresh(silent = true) },
            onDismiss = { showCsvImport = false },
        )
    }
}
