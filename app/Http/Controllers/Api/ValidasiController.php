<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Pemeriksaan;
use App\Models\Validasi;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class ValidasiController extends Controller
{
    /**
     * Menampilkan data validasi.
     *
     * Bidan : dapat melihat semua validasi.
     * Kader : hanya dapat melihat validasi dari pemeriksaannya sendiri.
     */
    public function index(Request $request)
    {
        $user = $request->user();

        $query = Validasi::with([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        /*
        |--------------------------------------------------------------------------
        | Hak akses berdasarkan role
        |--------------------------------------------------------------------------
        */

        if ($user->role === 'kader') {
            $query->whereHas('pemeriksaan', function ($q) use ($user) {
                $q->where('kader_id', $user->id);
            });
        }

        /*
        |--------------------------------------------------------------------------
        | Filter status
        |--------------------------------------------------------------------------
        */

        if ($request->filled('status')) {
            $query->where('status', $request->status);
        }

        $validasis = $query
            ->latest('tanggal_validasi')
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Data validasi berhasil diambil.',
            'data' => $validasis,
        ]);
    }

    /**
     * Menampilkan satu data validasi.
     */
    public function show(
        Request $request,
        Validasi $validasi
    ) {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Kader hanya dapat melihat validasi pemeriksaannya sendiri
        |--------------------------------------------------------------------------
        */

        if (
            $user->role === 'kader' &&
            $validasi->pemeriksaan->kader_id !== $user->id
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke data validasi ini.',
            ], 403);
        }

        $validasi->load([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Detail validasi berhasil diambil.',
            'data' => $validasi,
        ]);
    }

    /**
     * Membuat validasi pemeriksaan.
     *
     * Hanya Bidan.
     */
    public function store(Request $request)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat melakukan validasi.',
            ], 403);
        }

        $data = $request->validate([
            'pemeriksaan_id' => [
                'required',
                'exists:pemeriksaans,id',
            ],

            'status' => [
                'required',
                'in:disetujui,ditolak',
            ],

            'catatan' => [
                'nullable',
                'string',
            ],

            'klasifikasi_kondisi' => [
                'nullable',
                'in:normal,dalam_pemantauan,berisiko',
            ],
        ]);

        $pemeriksaan = Pemeriksaan::findOrFail(
            $data['pemeriksaan_id']
        );

        /*
        |--------------------------------------------------------------------------
        | Pemeriksaan hanya boleh divalidasi sekali
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->status_validasi !== 'menunggu') {
            return response()->json([
                'success' => false,
                'message' => 'Pemeriksaan ini sudah divalidasi sebelumnya.',
            ], 422);
        }

        $validasi = DB::transaction(function () use (
            $data,
            $pemeriksaan,
            $user
        ) {
            $validasi = Validasi::create([
                'pemeriksaan_id' => $pemeriksaan->id,
                'bidan_id' => $user->id,
                'status' => $data['status'],
                'catatan' => $data['catatan'] ?? null,
                'tanggal_validasi' => now(),
            ]);

            $pemeriksaan->update([
                'status_validasi'     => $data['status'],
                'klasifikasi_kondisi' => $data['klasifikasi_kondisi'] ?? null,
            ]);

            return $validasi;
        });

        $validasi->load([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => $data['status'] === 'disetujui'
                ? 'Pemeriksaan berhasil disetujui.'
                : 'Pemeriksaan berhasil ditolak.',
            'data' => $validasi,
        ], 201);
    }

    /**
     * Mengubah validasi.
     *
     * Hanya Bidan.
     */
    public function update(
        Request $request,
        Validasi $validasi
    ) {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah validasi.',
            ], 403);
        }

        $data = $request->validate([
            'status' => [
                'required',
                'in:disetujui,ditolak',
            ],

            'catatan' => [
                'nullable',
                'string',
            ],
        ]);

        DB::transaction(function () use (
            $validasi,
            $data
        ) {
            $validasi->update([
                'status' => $data['status'],
                'catatan' => $data['catatan'] ?? null,
                'tanggal_validasi' => now(),
            ]);

            $validasi->pemeriksaan()->update([
                'status_validasi' => $data['status'],
            ]);
        });

        $validasi->fresh();

        $validasi->load([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
            'pemeriksaan.kunjungan',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Data validasi berhasil diperbarui.',
            'data' => $validasi,
        ]);
    }

    /**
     * Menghapus validasi.
     *
     * Tidak diperbolehkan.
     */
    public function destroy(Validasi $validasi)
    {
        return response()->json([
            'success' => false,
            'message' => 'Data validasi tidak dapat dihapus.',
        ], 422);
    }
}