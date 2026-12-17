<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Pemeriksaan;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Storage;

/**
 * Access Layer tervalidasi untuk file sensitif / dokumen unggahan.
 * File tidak diakses langsung melalui URL public tanpa autentikasi & otorisasi.
 */
class SecureFileController extends Controller
{
    private const ALLOWED_FOLDERS = ['anak', 'pemeriksaan'];

    public function show(Request $request, string $folder, string $filename)
    {
        if (!in_array($folder, self::ALLOWED_FOLDERS, true)) {
            return response()->json([
                'success' => false,
                'message' => 'Kategori file tidak valid.',
            ], 404);
        }

        // Cegah path traversal
        $safeFilename = basename($filename);
        $relativePath = "{$folder}/{$safeFilename}";
        $user = $request->user();

        // Validasi hak akses kepemilikan data untuk role kader
        if ($user->role === 'kader' && $user->posyandu_id) {
            if ($folder === 'anak') {
                $allowed = Anak::where('foto', $relativePath)
                    ->where('posyandu_id', $user->posyandu_id)
                    ->exists();
            } else {
                $allowed = Pemeriksaan::where('foto', $relativePath)
                    ->whereHas('anak', fn ($q) => $q->where('posyandu_id', $user->posyandu_id))
                    ->exists();
            }

            if (!$allowed) {
                return response()->json([
                    'success' => false,
                    'message' => 'Anda tidak memiliki izin mengakses file ini.',
                ], 403);
            }
        }

        // Prioritaskan penyimpanan privat (disk 'local'), fallback ke disk 'public' untuk file lama
        if (Storage::disk('local')->exists($relativePath)) {
            return Storage::disk('local')->response($relativePath);
        }

        if (Storage::disk('public')->exists($relativePath)) {
            return Storage::disk('public')->response($relativePath);
        }

        return response()->json([
            'success' => false,
            'message' => 'File tidak ditemukan.',
        ], 404);
    }
}
