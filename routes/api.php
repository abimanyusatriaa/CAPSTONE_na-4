<?php

use App\Http\Controllers\Api\AnakController;
use App\Http\Controllers\Api\AnakImportController;
use App\Http\Controllers\Api\AuthController;
use App\Http\Controllers\Api\DashboardController;
use App\Http\Controllers\Api\DiagnosisController;
use App\Http\Controllers\Api\HasilChecklistController;
use App\Http\Controllers\Api\KaderController;
use App\Http\Controllers\Api\KaderImportController;
use App\Http\Controllers\Api\KunjunganController;
use App\Http\Controllers\Api\LaporanController;
use App\Http\Controllers\Api\MonitoringController;
use App\Http\Controllers\Api\PemeriksaanController;
use App\Http\Controllers\Api\PosyanduController;
use App\Http\Controllers\Api\SecureFileController;
use App\Http\Controllers\Api\TindakLanjutController;
use App\Http\Controllers\Api\ValidasiController;
use App\Http\Controllers\Api\WilayahController;
use Illuminate\Support\Facades\Route;

Route::post('/login', [AuthController::class, 'login'])->middleware('throttle:login');

Route::middleware(['auth:sanctum', 'throttle:api'])->group(function () {

    Route::post('/logout', [AuthController::class, 'logout']);

    Route::get('/me', function (Illuminate\Http\Request $request) {
        return response()->json([
            'success' => true,
            'data' => $request->user()->load('posyandu'),
        ]);
    });

    Route::put('/me', function (Illuminate\Http\Request $request) {
        $user = $request->user();
        $validated = $request->validate([
            'name' => ['required', 'string', 'max:255'],
            'no_telepon' => ['nullable', 'string', 'max:20'],
            'alamat' => ['nullable', 'string', 'max:500'],
        ]);
        $user->update($validated);
        return response()->json([
            'success' => true,
            'message' => 'Profil berhasil diperbarui.',
            'data' => $user->fresh()->load('posyandu'),
        ]);
    });

    Route::put('/me/password', function (Illuminate\Http\Request $request) {
        $user = $request->user();
        $validated = $request->validate([
            'current_password' => ['required', 'string'],
            'password' => ['required', 'string', 'min:6', 'confirmed'],
        ], [
            'current_password.required' => 'Kata sandi saat ini wajib diisi.',
            'password.required' => 'Kata sandi baru wajib diisi.',
            'password.min' => 'Kata sandi baru minimal 6 karakter.',
            'password.confirmed' => 'Konfirmasi kata sandi baru tidak cocok.',
        ]);

        if (!Illuminate\Support\Facades\Hash::check($validated['current_password'], $user->password)) {
            return response()->json([
                'success' => false,
                'message' => 'Kata sandi saat ini tidak sesuai.',
            ], 422);
        }

        $user->update([
            'password' => Illuminate\Support\Facades\Hash::make($validated['password']),
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Kata sandi berhasil diperbarui.',
        ]);
    });

    Route::get('/wilayah', [WilayahController::class, 'index']);

    Route::apiResource('posyandu', PosyanduController::class);

    // Import routes — must be BEFORE apiResource to avoid {anak} wildcard collision
    Route::get('/anak/template',         [AnakImportController::class, 'downloadTemplate']);
    Route::post('/anak/validate-import', [AnakImportController::class, 'validateImport']);
    Route::post('/anak/import',          [AnakImportController::class, 'import']);

    Route::apiResource('anak', AnakController::class);

    // Import Kader routes — must be BEFORE apiResource to avoid {kader} wildcard collision
    Route::get('/kader/template',         [KaderImportController::class, 'downloadTemplate']);
    Route::post('/kader/validate-import', [KaderImportController::class, 'validateImport']);
    Route::post('/kader/import',          [KaderImportController::class, 'import']);

    Route::post('/kader/{kader}/reset-password', [KaderController::class, 'resetPassword']);
    Route::post('/kader/{kader}/toggle-status',   [KaderController::class, 'toggleStatus']);
    Route::apiResource('kader', KaderController::class);

    Route::post('/kunjungan/{kunjungan}/batalkan',   [KunjunganController::class, 'batalkan']);
    Route::post('/kunjungan/{kunjungan}/selesaikan', [KunjunganController::class, 'selesaikan']);
    Route::apiResource('kunjungan', KunjunganController::class);

    Route::apiResource('pemeriksaan', PemeriksaanController::class);
    Route::apiResource('validasi', ValidasiController::class);
    Route::apiResource('diagnosis', DiagnosisController::class);
    Route::apiResource('hasil-checklist', HasilChecklistController::class);
    Route::apiResource('tindak-lanjut', TindakLanjutController::class);

    Route::get('/dashboard', [DashboardController::class, 'index']);
    Route::get('/dashboard/peta', [DashboardController::class, 'peta']);

    Route::get('/monitoring', [MonitoringController::class, 'index']);
    Route::get('/monitoring/{id}', [MonitoringController::class, 'show']);
    Route::post('/imunisasi/catat', [MonitoringController::class, 'catatImunisasi']);
    Route::post('/imunisasi/tunda', [MonitoringController::class, 'tundaImunisasi']);

    Route::get('/laporan', [LaporanController::class, 'index']);

    // Akses file tervalidasi melalui controller (bukan direct URL public)
    Route::get('/files/{folder}/{filename}', [SecureFileController::class, 'show'])
        ->where(['folder' => 'anak|pemeriksaan', 'filename' => '[A-Za-z0-9._-]+']);
});
