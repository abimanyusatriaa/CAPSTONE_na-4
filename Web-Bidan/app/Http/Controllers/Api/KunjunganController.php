<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Kunjungan;
use App\Models\Posyandu;
use App\Models\User;
use Carbon\Carbon;
use Illuminate\Http\Request;

class KunjunganController extends Controller
{
    /**
     * Menampilkan data jadwal kunjungan.
     *
     * Akses:
     * - Admin: melihat seluruh jadwal
     * - Bidan: melihat seluruh jadwal
     * - Kader: hanya melihat jadwal miliknya sendiri
     */
    public function index(Request $request)
    {
        $user = $request->user();

        $query = Kunjungan::select([
            'id',
            'posyandu_id',
            'kader_id',
            'bidan_id',
            'tanggal_kunjungan',
            'waktu_mulai',
            'waktu_selesai',
            'lokasi',
            'keterangan',
            'status',
            'created_at',
            'updated_at',
        ])->with([
            'posyandu:id,kalurahan_id,nama_posyandu,keterangan_wilayah,kelurahan,dusun',
            'posyandu.kalurahan:id,nama,mode_posyandu',
            'kader:id,name,email,posyandu_id',
            'bidan:id,name,email',
        ]);

        // Jika Kader, batasi hanya jadwal yang ditugaskan khusus kepadanya (sinkron dengan Data Kader Bidan)
        if ($user->role === 'kader') {
            $query->where('kader_id', $user->id);
        }

        // Filter Posyandu
        if ($request->filled('posyandu_id')) {
            $query->where('posyandu_id', $request->posyandu_id);
        }

        // Filter Kalurahan
        if ($request->filled('kalurahan_id')) {
            $kalId = $request->kalurahan_id;
            $query->whereHas('posyandu', fn ($qp) => $qp->where('kalurahan_id', $kalId));
        }

        // Filter Kader (khusus Bidan & Admin)
        if ($request->filled('kader_id') && $user->role !== 'kader') {
            $query->where('kader_id', $request->kader_id);
        }

        // Filter Status
        if ($request->filled('status')) {
            $query->where('status', $request->status);
        }

        // Filter Tanggal Spesifik
        if ($request->filled('tanggal')) {
            $query->whereDate('tanggal_kunjungan', $request->tanggal);
        }

        // Filter Rentang Tanggal
        if ($request->filled('tanggal_dari')) {
            $query->whereDate('tanggal_kunjungan', '>=', $request->tanggal_dari);
        }
        if ($request->filled('tanggal_sampai')) {
            $query->whereDate('tanggal_kunjungan', '<=', $request->tanggal_sampai);
        }

        // Pencarian umum
        if ($request->filled('search')) {
            $s = $request->search;
            $query->where(function ($q) use ($s) {
                $q->where('lokasi', 'like', "%{$s}%")
                  ->orWhere('keterangan', 'like', "%{$s}%")
                  ->orWhereHas('posyandu', fn($qp) => $qp->where('nama_posyandu', 'like', "%{$s}%"))
                  ->orWhereHas('kader', fn($qk) => $qk->where('name', 'like', "%{$s}%"))
                  ->orWhereHas('bidan', fn($qb) => $qb->where('name', 'like', "%{$s}%"));
            });
        }

        $perPage = min(max((int) $request->input('per_page', 100), 1), 100);
        $paginator = $query
            ->orderByDesc('tanggal_kunjungan')
            ->orderByDesc('id')
            ->paginate($perPage);

        return response()->json([
            'success' => true,
            'message' => 'Data jadwal kunjungan berhasil diambil.',
            'data' => $paginator->items(),
            'pagination' => [
                'current_page' => $paginator->currentPage(),
                'per_page' => $paginator->perPage(),
                'total' => $paginator->total(),
                'last_page' => $paginator->lastPage(),
            ],
        ]);
    }

    /**
     * Membuat jadwal kunjungan baru.
     *
     * Hanya Bidan yang dapat membuat jadwal.
     */
    public function store(Request $request)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat membuat jadwal kunjungan.',
            ], 403);
        }

        $messages = [
            'kader_id.required'          => 'Kader yang bertugas wajib dipilih.',
            'kader_id.exists'            => 'Kader yang dipilih tidak ditemukan dalam sistem.',
            'posyandu_id.required'       => 'Posyandu kader wajib terisi.',
            'posyandu_id.exists'         => 'Posyandu tidak valid.',
            'lokasi.required'            => 'Lokasi kunjungan wajib dipilih dari daftar Posyandu.',
            'tanggal_kunjungan.required' => 'Tanggal kunjungan wajib diisi.',
            'tanggal_kunjungan.date'     => 'Format tanggal kunjungan tidak valid.',
            'tanggal_kunjungan.after_or_equal' => 'Tanggal jadwal kunjungan baru tidak boleh di masa lalu.',
            'waktu_mulai.date_format'    => 'Format waktu mulai harus HH:mm (contoh: 08:30).',
            'waktu_selesai.date_format'  => 'Format waktu selesai harus HH:mm (contoh: 11:30).',
            'waktu_selesai.after'        => 'Waktu selesai harus setelah waktu mulai.',
        ];

        $today = Carbon::today()->toDateString();

        $data = $request->validate([
            'kader_id'          => ['required', 'exists:users,id'],
            'posyandu_id'       => ['required', 'exists:posyandus,id'],
            'lokasi'            => ['required', 'string', 'max:255'],
            'tanggal_kunjungan' => ['required', 'date', "after_or_equal:{$today}"],
            'waktu_mulai'       => ['nullable', 'date_format:H:i'],
            'waktu_selesai'     => ['nullable', 'date_format:H:i', 'after:waktu_mulai'],
            'keterangan'        => ['nullable', 'string'],
        ], $messages);

        // 1. Verifikasi kader aktif
        $kader = User::findOrFail($data['kader_id']);
        if ($kader->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Pengguna yang dipilih bukan Kader.',
                'errors'  => ['kader_id' => ['Pengguna yang dipilih bukan Kader.']],
            ], 422);
        }

        if ($kader->status_aktif !== 'aktif') {
            return response()->json([
                'success' => false,
                'message' => 'Kader yang dipilih tidak aktif.',
                'errors'  => ['kader_id' => ['Hanya kader berstatus aktif yang dapat diberikan jadwal penugasan.']],
            ], 422);
        }

        // Posyandu otomatis dari kader jika ada
        if ($kader->posyandu_id && $data['posyandu_id'] != $kader->posyandu_id) {
            $data['posyandu_id'] = $kader->posyandu_id;
        }

        // Validasi lokasi harus salah satu label posyandu yang valid (bukan teks bebas)
        $validLokasiLabels = Posyandu::with('kalurahan')->get()->map(fn ($p) => $p->nama_lengkap)->all();
        if (!in_array(trim($data['lokasi']), $validLokasiLabels, true)) {
            return response()->json([
                'success' => false,
                'message' => 'Lokasi kunjungan harus dipilih dari daftar label Posyandu yang valid.',
                'errors'  => ['lokasi' => ['Lokasi kunjungan harus dipilih dari daftar label Posyandu yang valid (contoh: "Melati (Ambarketawang)").']],
            ], 422);
        }

        // 2. Cek bentrok jadwal pada kader yang sama
        $hasTime = !empty($data['waktu_mulai']) && !empty($data['waktu_selesai']);

        $conflictQuery = Kunjungan::where('kader_id', $data['kader_id'])
            ->whereDate('tanggal_kunjungan', $data['tanggal_kunjungan'])
            ->where('status', '!=', 'dibatalkan');

        if ($hasTime) {
            $conflictQuery->where(function ($q) use ($data) {
                $q->where(function ($sub) use ($data) {
                    $sub->whereNotNull('waktu_mulai')
                        ->whereNotNull('waktu_selesai')
                        ->where('waktu_mulai', '<', $data['waktu_selesai'])
                        ->where('waktu_selesai', '>', $data['waktu_mulai']);
                })->orWhere(function ($sub) {
                    $sub->whereNull('waktu_mulai')
                        ->orWhereNull('waktu_selesai');
                });
            });
        }

        $bentrok = $conflictQuery->exists();

        if ($bentrok) {
            $msg = $hasTime
                ? 'Kader sudah memiliki jadwal kunjungan lain pada tanggal dan jam yang sama (bentrok).'
                : 'Kader sudah memiliki jadwal kunjungan lain pada tanggal yang sama.';

            return response()->json([
                'success' => false,
                'message' => $msg,
                'errors'  => [
                    'tanggal_kunjungan' => [$msg],
                ],
            ], 422);
        }

        // Status awal selalu terjadwal & bidan_id otomatis dari user login
        $data['status'] = 'terjadwal';
        $data['bidan_id'] = $user->id;

        $kunjungan = Kunjungan::create($data);

        $kunjungan->load([
            'posyandu',
            'kader',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Jadwal kunjungan berhasil dibuat.',
            'data'    => $kunjungan,
        ], 201);
    }

    /**
     * Menampilkan detail jadwal kunjungan.
     */
    public function show(Request $request, Kunjungan $kunjungan)
    {
        $user = $request->user();

        if ($user->role === 'kader' && $kunjungan->kader_id != $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke jadwal kunjungan ini.',
            ], 403);
        }

        $kunjungan->load([
            'posyandu',
            'kader',
            'bidan',
            'pemeriksaan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Detail jadwal kunjungan berhasil diambil.',
            'data'    => $kunjungan,
        ]);
    }

    /**
     * Memperbarui jadwal kunjungan.
     *
     * Hanya Bidan yang dapat mengubah jadwal.
     */
    public function update(Request $request, Kunjungan $kunjungan)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah jadwal kunjungan.',
            ], 403);
        }

        $messages = [
            'kader_id.required'          => 'Kader yang bertugas wajib dipilih.',
            'kader_id.exists'            => 'Kader tidak valid.',
            'posyandu_id.required'       => 'Posyandu kader wajib terisi.',
            'lokasi.required'            => 'Lokasi kunjungan wajib dipilih dari daftar Posyandu.',
            'tanggal_kunjungan.required' => 'Tanggal kunjungan wajib diisi.',
            'waktu_mulai.date_format'    => 'Format waktu mulai harus HH:mm (contoh: 08:30).',
            'waktu_selesai.date_format'  => 'Format waktu selesai harus HH:mm (contoh: 11:30).',
            'waktu_selesai.after'        => 'Waktu selesai harus setelah waktu mulai.',
            'status.required'            => 'Status jadwal wajib dipilih.',
            'status.in'                  => 'Status tidak valid.',
        ];

        $data = $request->validate([
            'kader_id'          => ['required', 'exists:users,id'],
            'posyandu_id'       => ['required', 'exists:posyandus,id'],
            'lokasi'            => ['required', 'string', 'max:255'],
            'tanggal_kunjungan' => ['required', 'date'],
            'waktu_mulai'       => ['nullable', 'date_format:H:i'],
            'waktu_selesai'     => ['nullable', 'date_format:H:i', 'after:waktu_mulai'],
            'status'            => ['required', 'in:terjadwal,berlangsung,selesai,dibatalkan'],
            'keterangan'        => ['nullable', 'string'],
        ], $messages);

        // Verifikasi kader
        $kader = User::findOrFail($data['kader_id']);
        if ($kader->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Pengguna yang dipilih bukan Kader.',
                'errors'  => ['kader_id' => ['Pengguna yang dipilih bukan Kader.']],
            ], 422);
        }

        // Verifikasi lokasi harus salah satu label posyandu yang valid (bukan teks bebas)
        $validLokasiLabels = Posyandu::with('kalurahan')->get()->map(fn ($p) => $p->nama_lengkap)->all();
        if (!in_array(trim($data['lokasi']), $validLokasiLabels, true)) {
            return response()->json([
                'success' => false,
                'message' => 'Lokasi kunjungan harus dipilih dari daftar label Posyandu yang valid.',
                'errors'  => ['lokasi' => ['Lokasi kunjungan harus dipilih dari daftar label Posyandu yang valid (contoh: "Melati (Ambarketawang)").']],
            ], 422);
        }

        // Cek bentrok jadwal pada kader yang sama (kecuali dirinya sendiri dan kecuali dibatalkan)
        if ($data['status'] !== 'dibatalkan') {
            $hasTime = !empty($data['waktu_mulai']) && !empty($data['waktu_selesai']);

            $conflictQuery = Kunjungan::where('kader_id', $data['kader_id'])
                ->where('id', '!=', $kunjungan->id)
                ->whereDate('tanggal_kunjungan', $data['tanggal_kunjungan'])
                ->where('status', '!=', 'dibatalkan');

            if ($hasTime) {
                $conflictQuery->where(function ($q) use ($data) {
                    $q->where(function ($sub) use ($data) {
                        $sub->whereNotNull('waktu_mulai')
                            ->whereNotNull('waktu_selesai')
                            ->where('waktu_mulai', '<', $data['waktu_selesai'])
                            ->where('waktu_selesai', '>', $data['waktu_mulai']);
                    })->orWhere(function ($sub) {
                        $sub->whereNull('waktu_mulai')
                            ->orWhereNull('waktu_selesai');
                    });
                });
            }

            $bentrok = $conflictQuery->exists();

            if ($bentrok) {
                $msg = $hasTime
                    ? 'Kader sudah memiliki jadwal kunjungan lain pada tanggal dan jam yang sama (bentrok).'
                    : 'Kader sudah memiliki jadwal kunjungan lain pada tanggal yang sama.';

                return response()->json([
                    'success' => false,
                    'message' => $msg,
                    'errors'  => [
                        'tanggal_kunjungan' => [$msg],
                    ],
                ], 422);
            }
        }

        $kunjungan->update($data);

        $kunjungan->load([
            'posyandu',
            'kader',
            'bidan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Jadwal kunjungan berhasil diperbarui.',
            'data'    => $kunjungan,
        ]);
    }

    /**
     * Membatalkan jadwal kunjungan (soft cancel, ubah status menjadi dibatalkan).
     */
    public function batalkan(Request $request, Kunjungan $kunjungan)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat membatalkan jadwal kunjungan.',
            ], 403);
        }

        $kunjungan->update(['status' => 'dibatalkan']);

        return response()->json([
            'success' => true,
            'message' => 'Jadwal kunjungan berhasil dibatalkan.',
            'data'    => $kunjungan->fresh()->load(['posyandu', 'kader', 'bidan']),
        ]);
    }

    /**
     * Menandai jadwal kunjungan selesai.
     */
    public function selesaikan(Request $request, Kunjungan $kunjungan)
    {
        $user = $request->user();

        // Bidan atau Kader bertugas dapat menandai selesai
        if ($user->role === 'kader' && $kunjungan->kader_id != $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki hak akses untuk jadwal ini.',
            ], 403);
        }

        $kunjungan->update(['status' => 'selesai']);

        return response()->json([
            'success' => true,
            'message' => 'Jadwal kunjungan berhasil ditandai selesai.',
            'data'    => $kunjungan->fresh()->load(['posyandu', 'kader', 'bidan']),
        ]);
    }

    /**
     * Menghapus jadwal kunjungan.
     * Mengikuti aturan: Jangan hapus fisik jika jadwal memiliki data terkait,
     * ubah status menjadi dibatalkan jika diminta menghapus.
     */
    public function destroy(Request $request, Kunjungan $kunjungan)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengelola jadwal kunjungan.',
            ], 403);
        }

        if ($kunjungan->pemeriksaan()->exists()) {
            return response()->json([
                'success' => false,
                'message' => 'Jadwal tidak dapat dihapus karena sudah memiliki data pemeriksaan. Silakan batalkan jadwal.',
            ], 422);
        }

        // Ubah status menjadi dibatalkan daripada hapus fisik
        $kunjungan->update(['status' => 'dibatalkan']);

        return response()->json([
            'success' => true,
            'message' => 'Jadwal kunjungan berhasil dibatalkan.',
        ]);
    }
}
