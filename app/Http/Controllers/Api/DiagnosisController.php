<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Diagnosis;
use App\Models\Pemeriksaan;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class DiagnosisController extends Controller
{
    /**
     * Menampilkan semua data diagnosis.
     *
     * Bidan : dapat melihat semua diagnosis.
     * Kader : hanya dapat melihat diagnosis dari pemeriksaannya sendiri.
     */
    public function index(Request $request)
    {
        $user = $request->user();

        $query = Diagnosis::with([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        // Kader hanya melihat diagnosis dari pemeriksaan miliknya
        if ($user->role === 'kader') {
            $query->whereHas('pemeriksaan', function ($q) use ($user) {
                $q->where('kader_id', $user->id);
            });
        }

        // Filter berdasarkan status diagnosis
        if ($request->filled('status')) {
            $query->where('status', $request->status);
        }

        // Filter berdasarkan pemeriksaan
        if ($request->filled('pemeriksaan_id')) {
            $query->where(
                'pemeriksaan_id',
                $request->pemeriksaan_id
            );
        }

        $diagnosis = $query
            ->latest('tanggal_diagnosis')
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Data diagnosis berhasil diambil.',
            'data' => $diagnosis,
        ]);
    }


    /**
     * Menampilkan satu diagnosis berdasarkan ID.
     *
     * Tidak menggunakan Route Model Binding.
     */
    public function show(Request $request, $id)
    {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Cari diagnosis secara manual
        |--------------------------------------------------------------------------
        */

        $diagnosis = Diagnosis::with([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ])->find($id);

        /*
        |--------------------------------------------------------------------------
        | Jika diagnosis tidak ditemukan
        |--------------------------------------------------------------------------
        */

        if (!$diagnosis) {
            return response()->json([
                'success' => false,
                'message' => 'Diagnosis tidak ditemukan.',
            ], 404);
        }

        /*
        |--------------------------------------------------------------------------
        | Pastikan pemeriksaan tersedia
        |--------------------------------------------------------------------------
        */

        if (!$diagnosis->pemeriksaan) {
            return response()->json([
                'success' => false,
                'message' => 'Data pemeriksaan untuk diagnosis ini tidak ditemukan.',
            ], 404);
        }

        /*
        |--------------------------------------------------------------------------
        | Hak akses Kader
        |--------------------------------------------------------------------------
        */

        if (
            $user->role === 'kader' &&
            $diagnosis->pemeriksaan->kader_id != $user->id
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke diagnosis ini.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Berhasil
        |--------------------------------------------------------------------------
        */

        return response()->json([
            'success' => true,
            'message' => 'Detail diagnosis berhasil diambil.',
            'data' => $diagnosis,
        ]);
    }


    /**
     * Membuat diagnosis baru.
     *
     * Hanya Bidan.
     */
    public function store(Request $request)
    {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Hanya Bidan
        |--------------------------------------------------------------------------
        */

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat membuat diagnosis.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Validasi input
        |--------------------------------------------------------------------------
        */

        $data = $request->validate([
            'pemeriksaan_id' => [
                'required',
                'exists:pemeriksaans,id',
            ],

            'status' => [
                'required',
                'in:sehat,sakit,kurang_gizi,perlu_penanganan,kondisi_gawat',
            ],

            'catatan' => [
                'nullable',
                'string',
            ],
        ]);

        /*
        |--------------------------------------------------------------------------
        | Ambil pemeriksaan
        |--------------------------------------------------------------------------
        */

        $pemeriksaan = Pemeriksaan::find(
            $data['pemeriksaan_id']
        );

        if (!$pemeriksaan) {
            return response()->json([
                'success' => false,
                'message' => 'Data pemeriksaan tidak ditemukan.',
            ], 404);
        }

        /*
        |--------------------------------------------------------------------------
        | Pemeriksaan harus sudah disetujui
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->status_validasi !== 'disetujui') {
            return response()->json([
                'success' => false,
                'message' => 'Diagnosis hanya dapat dibuat untuk pemeriksaan yang sudah disetujui.',
            ], 422);
        }

        /*
        |--------------------------------------------------------------------------
        | Satu pemeriksaan hanya boleh memiliki satu diagnosis
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->diagnosis()->exists()) {
            return response()->json([
                'success' => false,
                'message' => 'Pemeriksaan ini sudah memiliki diagnosis.',
            ], 422);
        }

        /*
        |--------------------------------------------------------------------------
        | Simpan diagnosis
        |--------------------------------------------------------------------------
        */

        $diagnosis = DB::transaction(function () use (
            $data,
            $pemeriksaan,
            $user
        ) {
            return Diagnosis::create([
                'pemeriksaan_id' => $pemeriksaan->id,
                'bidan_id' => $user->id,
                'status' => $data['status'],
                'catatan' => $data['catatan'] ?? null,
                'tanggal_diagnosis' => now(),
            ]);
        });

        /*
        |--------------------------------------------------------------------------
        | Ambil relasi
        |--------------------------------------------------------------------------
        */

        $diagnosis->load([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Diagnosis berhasil disimpan.',
            'data' => $diagnosis,
        ], 201);
    }


    /**
     * Mengubah diagnosis.
     *
     * Hanya Bidan.
     */
    public function update(Request $request, $id)
    {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Hanya Bidan
        |--------------------------------------------------------------------------
        */

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah diagnosis.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Cari diagnosis
        |--------------------------------------------------------------------------
        */

        $diagnosis = Diagnosis::find($id);

        if (!$diagnosis) {
            return response()->json([
                'success' => false,
                'message' => 'Diagnosis tidak ditemukan.',
            ], 404);
        }

        /*
        |--------------------------------------------------------------------------
        | Validasi
        |--------------------------------------------------------------------------
        */

        $data = $request->validate([
            'status' => [
                'required',
                'in:sehat,sakit,kurang_gizi,perlu_penanganan,kondisi_gawat',
            ],

            'catatan' => [
                'nullable',
                'string',
            ],
        ]);

        /*
        |--------------------------------------------------------------------------
        | Update diagnosis
        |--------------------------------------------------------------------------
        */

        DB::transaction(function () use (
            $diagnosis,
            $data
        ) {
            $diagnosis->update([
                'status' => $data['status'],
                'catatan' => $data['catatan'] ?? null,
                'tanggal_diagnosis' => now(),
            ]);
        });

        /*
        |--------------------------------------------------------------------------
        | Refresh data
        |--------------------------------------------------------------------------
        */

        $diagnosis = $diagnosis->fresh();

        $diagnosis->load([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Diagnosis berhasil diperbarui.',
            'data' => $diagnosis,
        ]);
    }


    /**
     * Menghapus diagnosis.
     *
     * Hanya Bidan.
     */
    public function destroy(Request $request, $id)
    {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Hanya Bidan
        |--------------------------------------------------------------------------
        */

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menghapus diagnosis.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Cari diagnosis
        |--------------------------------------------------------------------------
        */

        $diagnosis = Diagnosis::find($id);

        if (!$diagnosis) {
            return response()->json([
                'success' => false,
                'message' => 'Diagnosis tidak ditemukan.',
            ], 404);
        }

        /*
        |--------------------------------------------------------------------------
        | Hapus
        |--------------------------------------------------------------------------
        */

        $diagnosis->delete();

        return response()->json([
            'success' => true,
            'message' => 'Diagnosis berhasil dihapus.',
        ]);
    }
}