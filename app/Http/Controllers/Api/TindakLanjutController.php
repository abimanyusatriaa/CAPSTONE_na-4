<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Pemeriksaan;
use App\Models\TindakLanjut;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class TindakLanjutController extends Controller
{
    /**
     * Menampilkan daftar tindak lanjut.
     * Bidan dapat melihat semua data.
     * Kader hanya dapat melihat tindak lanjut dari pemeriksaannya sendiri.
     */
    public function index(Request $request)
    {
        $user = $request->user();

        $query = TindakLanjut::with([
            'pemeriksaan.anak.posyandu',
            'pemeriksaan.diagnosis',
            'pemeriksaan.kader',
            'bidan',
        ]);

        // Batasi data yang dapat dilihat Kader.
        if ($user->role === 'kader') {
            $query->whereHas('pemeriksaan', function ($q) use ($user) {
                $q->where('kader_id', $user->id);
            });
        }

        // Filter berdasarkan status.
        if ($request->filled('status')) {
            $query->where('status', $request->status);
        }

        // Filter berdasarkan jenis tindak lanjut.
        if ($request->filled('jenis_tindak_lanjut')) {
            $query->where(
                'jenis_tindak_lanjut',
                $request->jenis_tindak_lanjut
            );
        }

        // Filter berdasarkan pemeriksaan.
        if ($request->filled('pemeriksaan_id')) {
            $query->where(
                'pemeriksaan_id',
                $request->pemeriksaan_id
            );
        }

        $tindakLanjuts = $query
            ->latest('tanggal_rencana')
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Data tindak lanjut berhasil diambil.',
            'data' => $tindakLanjuts,
        ]);
    }

    /**
     * Menampilkan detail tindak lanjut.
     */
    public function show(
        Request $request,
        TindakLanjut $tindakLanjut
    ) {
        $user = $request->user();

        $tindakLanjut->load([
            'pemeriksaan.anak.posyandu',
            'pemeriksaan.diagnosis',
            'pemeriksaan.kader',
            'bidan',
        ]);

        $pemeriksaan = $tindakLanjut->pemeriksaan;

        if (!$pemeriksaan) {
            return response()->json([
                'success' => false,
                'message' => 'Data pemeriksaan tidak ditemukan.',
            ], 404);
        }

        // Kader hanya boleh melihat tindak lanjut
        // yang berasal dari pemeriksaannya sendiri.
        if (
            $user->role === 'kader' &&
            $pemeriksaan->kader_id !== $user->id
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke tindak lanjut ini.',
            ], 403);
        }

        return response()->json([
            'success' => true,
            'message' => 'Detail tindak lanjut berhasil diambil.',
            'data' => $tindakLanjut,
        ]);
    }

    /**
     * Membuat tindak lanjut.
     * Hanya Bidan yang dapat membuat data.
     */
    public function store(Request $request)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat membuat tindak lanjut.',
            ], 403);
        }

        $data = $request->validate([
            'pemeriksaan_id' => [
                'required',
                'integer',
                'exists:pemeriksaans,id',
            ],

            'jenis_tindak_lanjut' => [
                'required',
                'in:pemantauan,kunjungan_ulang,rujukan,edukasi,Pemberian PMT,Konseling Gizi,Rujukan Puskesmas,Rujukan RS,Pemantauan Rutin,Lainnya',
            ],

            'keterangan' => [
                'nullable',
                'string',
            ],

            'catatan_klinis' => [
                'nullable',
                'string',
            ],

            'tanggal_rencana' => [
                'nullable',
                'date',
            ],
        ]);

        $pemeriksaan = Pemeriksaan::findOrFail($data['pemeriksaan_id']);

        // Pemeriksaan harus sudah disetujui.
        if ($pemeriksaan->status_validasi !== 'disetujui') {
            return response()->json([
                'success' => false,
                'message' => 'Tindak lanjut hanya dapat dibuat untuk pemeriksaan yang sudah disetujui.',
            ], 422);
        }

        $tindakLanjut = DB::transaction(function () use (
            $data,
            $pemeriksaan,
            $user
        ) {
            return TindakLanjut::create([
                'pemeriksaan_id'     => $pemeriksaan->id,
                'bidan_id'           => $user->id,
                'jenis_tindak_lanjut'=> $data['jenis_tindak_lanjut'],
                'keterangan'         => $data['keterangan'] ?? null,
                'catatan_klinis'     => $data['catatan_klinis'] ?? null,
                'tanggal_rencana'    => $data['tanggal_rencana'] ?? null,
                'status'             => 'direncanakan',
                'tanggal_selesai'    => null,
            ]);
        });

        $tindakLanjut->load([
            'pemeriksaan.anak.posyandu',
            'pemeriksaan.diagnosis',
            'pemeriksaan.kader',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Tindak lanjut berhasil dibuat.',
            'data' => $tindakLanjut,
        ], 201);
    }

    /**
     * Mengubah tindak lanjut.
     * Hanya Bidan yang dapat mengubah data.
     */
    public function update(
        Request $request,
        TindakLanjut $tindakLanjut
    ) {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah tindak lanjut.',
            ], 403);
        }

        $data = $request->validate([
            'jenis_tindak_lanjut' => [
                'required',
                'in:pemantauan,kunjungan_ulang,rujukan,edukasi,Pemberian PMT,Konseling Gizi,Rujukan Puskesmas,Rujukan RS,Pemantauan Rutin,Lainnya',
            ],

            'keterangan' => [
                'nullable',
                'string',
            ],

            'catatan_klinis' => [
                'nullable',
                'string',
            ],

            'tanggal_rencana' => [
                'nullable',
                'date',
            ],

            'status' => [
                'required',
                'in:direncanakan,berjalan,selesai,dibatalkan',
            ],

            'tanggal_selesai' => [
                'nullable',
                'date',
            ],
        ]);

        // Jika selesai, isi tanggal selesai secara otomatis
        // apabila tanggalnya belum diberikan.
        if ($data['status'] === 'selesai') {
            $data['tanggal_selesai'] =
                $data['tanggal_selesai'] ?? now()->toDateString();
        } else {
            // Status selain selesai tidak menyimpan tanggal selesai.
            $data['tanggal_selesai'] = null;
        }

        DB::transaction(function () use (
            $tindakLanjut,
            $data
        ) {
            $tindakLanjut->update($data);
        });

        $tindakLanjut->refresh();

        $tindakLanjut->load([
            'pemeriksaan.anak.posyandu',
            'pemeriksaan.diagnosis',
            'pemeriksaan.kader',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Tindak lanjut berhasil diperbarui.',
            'data' => $tindakLanjut,
        ]);
    }

    /**
     * Menghapus tindak lanjut.
     * Hanya Bidan yang dapat menghapus data.
     */
    public function destroy(
        Request $request,
        TindakLanjut $tindakLanjut
    ) {
        if ($request->user()->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menghapus tindak lanjut.',
            ], 403);
        }

        $tindakLanjut->delete();

        return response()->json([
            'success' => true,
            'message' => 'Tindak lanjut berhasil dihapus.',
        ]);
    }
}