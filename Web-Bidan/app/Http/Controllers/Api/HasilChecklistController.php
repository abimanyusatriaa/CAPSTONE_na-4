<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\HasilChecklist;
use App\Models\Pemeriksaan;
use Illuminate\Http\Request;

class HasilChecklistController extends Controller
{
    /**
     * Menampilkan hasil checklist.
     *
     * Bidan  : dapat melihat semua checklist.
     * Kader  : hanya dapat melihat checklist milik pemeriksaannya sendiri.
     */
    public function index(Request $request)
    {
        $user = $request->user();

        $query = HasilChecklist::with([
            'pemeriksaan.anak',
            'pemeriksaan.kader',
        ]);

        /*
        |--------------------------------------------------------------------------
        | Hak Akses
        |--------------------------------------------------------------------------
        */

        if ($user->role === 'kader') {
            $query->whereHas('pemeriksaan', function ($q) use ($user) {
                $q->where('kader_id', $user->id);
            });
        }

        /*
        |--------------------------------------------------------------------------
        | Filter pemeriksaan
        |--------------------------------------------------------------------------
        */

        if ($request->filled('pemeriksaan_id')) {
            $query->where('pemeriksaan_id', $request->pemeriksaan_id);
        }

        /*
        |--------------------------------------------------------------------------
        | Filter kategori
        |--------------------------------------------------------------------------
        */

        if ($request->filled('kategori')) {
            $query->where('kategori', $request->kategori);
        }

        $data = $query
            ->latest()
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Data hasil checklist berhasil diambil.',
            'data' => $data,
        ]);
    }

    /**
     * Menyimpan hasil checklist.
     */
    public function store(Request $request)
    {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Hanya Kader
        |--------------------------------------------------------------------------
        */

        if ($user->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Kader yang dapat menambahkan hasil checklist.',
            ], 403);
        }

        $validated = $request->validate([
            'pemeriksaan_id' => 'required|exists:pemeriksaans,id',
            'kategori' => 'required|string|max:100',
            'pertanyaan' => 'required|string',
            'hasil' => 'required|in:ya,tidak',
            'catatan' => 'nullable|string',
        ]);

        $pemeriksaan = Pemeriksaan::with('anak')
            ->findOrFail($validated['pemeriksaan_id']);

        /*
        |--------------------------------------------------------------------------
        | Pastikan pemeriksaan milik Kader yang login
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->kader_id !== $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak dapat menambahkan checklist pada pemeriksaan milik Kader lain.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Pemeriksaan yang ditolak tidak dapat diberi checklist
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->status_validasi === 'ditolak') {
            return response()->json([
                'success' => false,
                'message' => 'Checklist tidak dapat ditambahkan pada pemeriksaan yang ditolak.',
            ], 422);
        }

        $data = HasilChecklist::create($validated);

        return response()->json([
            'success' => true,
            'message' => 'Hasil checklist berhasil ditambahkan.',
            'data' => $data->load([
                'pemeriksaan.anak',
                'pemeriksaan.kader',
            ]),
        ], 201);
    }

    /**
     * Menampilkan satu hasil checklist.
     */
    public function show(
        Request $request,
        HasilChecklist $hasilChecklist
    ) {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Kader hanya dapat melihat checklist milik pemeriksaannya sendiri
        |--------------------------------------------------------------------------
        */

        if (
            $user->role === 'kader' &&
            $hasilChecklist->pemeriksaan->kader_id !== $user->id
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke hasil checklist ini.',
            ], 403);
        }

        return response()->json([
            'success' => true,
            'message' => 'Detail hasil checklist berhasil diambil.',
            'data' => $hasilChecklist->load([
                'pemeriksaan.anak',
                'pemeriksaan.kader',
            ]),
        ]);
    }

    /**
     * Mengubah hasil checklist.
     */
    public function update(
        Request $request,
        HasilChecklist $hasilChecklist
    ) {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Hanya Kader
        |--------------------------------------------------------------------------
        */

        if ($user->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Kader yang dapat mengubah hasil checklist.',
            ], 403);
        }

        $pemeriksaan = $hasilChecklist->pemeriksaan;

        /*
        |--------------------------------------------------------------------------
        | Pastikan milik Kader yang login
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->kader_id !== $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak dapat mengubah checklist milik Kader lain.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Pemeriksaan ditolak
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->status_validasi === 'ditolak') {
            return response()->json([
                'success' => false,
                'message' => 'Checklist pada pemeriksaan yang ditolak tidak dapat diubah.',
            ], 422);
        }

        $validated = $request->validate([
            'kategori' => 'sometimes|string|max:100',
            'pertanyaan' => 'sometimes|string',
            'hasil' => 'sometimes|in:ya,tidak',
            'catatan' => 'nullable|string',
        ]);

        $hasilChecklist->update($validated);

        return response()->json([
            'success' => true,
            'message' => 'Hasil checklist berhasil diperbarui.',
            'data' => $hasilChecklist
                ->fresh()
                ->load([
                    'pemeriksaan.anak',
                    'pemeriksaan.kader',
                ]),
        ]);
    }

    /**
     * Menghapus hasil checklist.
     */
    public function destroy(
        Request $request,
        HasilChecklist $hasilChecklist
    ) {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Hanya Kader
        |--------------------------------------------------------------------------
        */

        if ($user->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Kader yang dapat menghapus hasil checklist.',
            ], 403);
        }

        $pemeriksaan = $hasilChecklist->pemeriksaan;

        /*
        |--------------------------------------------------------------------------
        | Pastikan milik Kader yang login
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->kader_id !== $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak dapat menghapus checklist milik Kader lain.',
            ], 403);
        }

        $hasilChecklist->delete();

        return response()->json([
            'success' => true,
            'message' => 'Hasil checklist berhasil dihapus.',
        ]);
    }
}