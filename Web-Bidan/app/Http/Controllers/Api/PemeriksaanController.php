<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Kunjungan;
use App\Models\Pemeriksaan;
use Illuminate\Http\Request;
use Illuminate\Support\Carbon;
use Illuminate\Support\Facades\Storage;

class PemeriksaanController extends Controller
{
    public function index(Request $request)
    {
        $user = $request->user();

        $query = Pemeriksaan::select([
            'id',
            'anak_id',
            'kader_id',
            'kunjungan_id',
            'tanggal_pemeriksaan',
            'berat_badan',
            'tinggi_badan',
            'lingkar_kepala',
            'lila',
            'foto',
            'latitude',
            'longitude',
            'status_validasi',
            'klasifikasi_kondisi',
            'status_gizi',
            'created_at',
            'updated_at',
        ])->with([
            'anak:id,posyandu_id,nama,jenis_kelamin,tanggal_lahir,nama_orang_tua',
            'anak.posyandu:id,nama_posyandu,kelurahan,dusun',
            'kader:id,name,email,posyandu_id',
            'kunjungan:id,posyandu_id,kader_id,tanggal_kunjungan,lokasi,status',
            'validasi:id,pemeriksaan_id,bidan_id,status,catatan,tanggal_validasi',
        ]);

        /*
        |--------------------------------------------------------------------------
        | Hak Akses Data
        |--------------------------------------------------------------------------
        | Bidan dapat melihat semua pemeriksaan.
        | Kader dapat melihat pemeriksaan anak di posyandunya.
        |--------------------------------------------------------------------------
        */

        if ($user->role === 'kader' && $user->posyandu_id) {
            $query->whereHas('anak', function ($q) use ($user) {
                $q->where('posyandu_id', $user->posyandu_id);
            });
        }

        /*
        |--------------------------------------------------------------------------
        | Filter
        |--------------------------------------------------------------------------
        */

        if ($request->filled('status_validasi')) {
            $query->where(
                'status_validasi',
                $request->status_validasi
            );
        }

        if ($request->filled('anak_id')) {
            $query->where('anak_id', $request->anak_id);
        }

        /*
        |--------------------------------------------------------------------------
        | Filter Kader
        |--------------------------------------------------------------------------
        | Hanya Bidan yang boleh menggunakan filter kader_id.
        |--------------------------------------------------------------------------
        */

        if (
            $user->role === 'bidan' &&
            $request->filled('kader_id')
        ) {
            $query->where('kader_id', $request->kader_id);
        }

        $perPage = min(max((int) $request->input('per_page', 100), 1), 100);
        $paginator = $query
            ->orderByDesc('tanggal_pemeriksaan')
            ->orderByDesc('id')
            ->paginate($perPage);

        return response()->json([
            'success' => true,
            'message' => 'Data pemeriksaan berhasil diambil.',
            'data' => $paginator->items(),
            'pagination' => [
                'current_page' => $paginator->currentPage(),
                'per_page' => $paginator->perPage(),
                'total' => $paginator->total(),
                'last_page' => $paginator->lastPage(),
            ],
        ]);
    }

    public function store(Request $request)
    {
        /*
        |--------------------------------------------------------------------------
        | Cek Role
        |--------------------------------------------------------------------------
        | Hanya Kader yang dapat membuat pemeriksaan.
        |--------------------------------------------------------------------------
        */

        $kader = $request->user();

        if ($kader->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Kader yang dapat membuat pemeriksaan.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Validasi Request
        |--------------------------------------------------------------------------
        */

        $data = $request->validate([
            'anak_id' => [
                'required',
                'exists:anaks,id',
            ],

            'kunjungan_id' => [
                'nullable',
                'exists:kunjungans,id',
            ],

            'tanggal_pemeriksaan' => [
                'required',
                'date',
            ],

            'berat_badan' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'tinggi_badan' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'lingkar_kepala' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'lila' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'status_gizi' => [
                'nullable',
                'in:normal,kurang,buruk',
            ],

            'klasifikasi_kondisi' => [
                'nullable',
                'in:normal,dalam_pemantauan,berisiko',
            ],

            'foto' => [
                'nullable',
                'file',
                'mimes:jpg,jpeg,png,webp',
                'max:5120',
            ],

            'latitude' => [
                'nullable',
                'numeric',
                'between:-90,90',
            ],

            'longitude' => [
                'nullable',
                'numeric',
                'between:-180,180',
            ],

            'checklist' => [
                'nullable',
                'array',
            ],
            'checklist.*.kategori' => [
                'required_with:checklist',
                'string',
                'max:100',
            ],
            'checklist.*.pertanyaan' => [
                'required_with:checklist',
                'string',
            ],
            'checklist.*.hasil' => [
                'required_with:checklist',
                'in:ya,tidak',
            ],
            'checklist.*.catatan' => [
                'nullable',
                'string',
            ],
        ]);

        $checklistItems = $data['checklist'] ?? [];
        unset($data['checklist']);

        /*
        |--------------------------------------------------------------------------
        | Kader otomatis berdasarkan akun login
        |--------------------------------------------------------------------------
        */

        $data['kader_id'] = $kader->id;

        /*
        |--------------------------------------------------------------------------
        | Cek Anak
        |--------------------------------------------------------------------------
        */

        $anak = Anak::findOrFail($data['anak_id']);

        if ($kader->posyandu_id && $anak->posyandu_id != $kader->posyandu_id) {
            return response()->json([
                'success' => false,
                'message' => 'Anak tidak terdaftar pada Posyandu Anda.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Cek Kunjungan (Opsional untuk input langsung dari aplikasi Kader)
        |--------------------------------------------------------------------------
        */

        $tanggalPemeriksaan = Carbon::parse($data['tanggal_pemeriksaan']);

        if (!empty($data['kunjungan_id'])) {
            $kunjungan = Kunjungan::with('kader')
                ->findOrFail($data['kunjungan_id']);

            if ($kunjungan->kader_id != $kader->id) {
                return response()->json([
                    'success' => false,
                    'message' => 'Anda bukan Kader yang ditugaskan pada kunjungan ini.',
                ], 403);
            }

            if ($anak->posyandu_id != $kunjungan->posyandu_id) {
                return response()->json([
                    'success' => false,
                    'message' => 'Anak tidak terdaftar pada Posyandu tempat kunjungan.',
                ], 422);
            }

            $tanggalKunjungan = Carbon::parse($kunjungan->tanggal_kunjungan);

            if (!$tanggalPemeriksaan->isSameDay($tanggalKunjungan)) {
                return response()->json([
                    'success' => false,
                    'message' => 'Tanggal pemeriksaan harus sama dengan tanggal kunjungan.',
                ], 422);
            }

            if ($kunjungan->waktu_mulai && $kunjungan->waktu_selesai) {
                $waktuMulai = Carbon::parse(
                    $kunjungan->tanggal_kunjungan->format('Y-m-d')
                    . ' '
                    . $kunjungan->waktu_mulai
                );

                $waktuSelesai = Carbon::parse(
                    $kunjungan->tanggal_kunjungan->format('Y-m-d')
                    . ' '
                    . $kunjungan->waktu_selesai
                );

                if (
                    $tanggalPemeriksaan->lt($waktuMulai) ||
                    $tanggalPemeriksaan->gt($waktuSelesai)
                ) {
                    return response()->json([
                        'success' => false,
                        'message' => 'Waktu pemeriksaan harus berada dalam jadwal kunjungan.',
                    ], 422);
                }
            }

            $pemeriksaanSudahAda = Pemeriksaan::where('anak_id', $data['anak_id'])
                ->where('kunjungan_id', $data['kunjungan_id'])
                ->exists();

            if ($pemeriksaanSudahAda) {
                return response()->json([
                    'success' => false,
                    'message' => 'Anak sudah memiliki pemeriksaan pada kunjungan ini.',
                ], 422);
            }
        } else {
            // Jika kunjungan_id tidak dikirim dari mobile, cari jadwal terjadwal milik kader ini terlebih dahulu
            $kunjunganAktif = Kunjungan::where('posyandu_id', $anak->posyandu_id)
                ->where('kader_id', $kader->id)
                ->where('status', 'terjadwal')
                ->whereYear('tanggal_kunjungan', $tanggalPemeriksaan->year)
                ->whereMonth('tanggal_kunjungan', $tanggalPemeriksaan->month)
                ->orderBy('tanggal_kunjungan')
                ->first();

            if (!$kunjunganAktif) {
                $kunjunganAktif = Kunjungan::where('posyandu_id', $anak->posyandu_id)
                    ->whereDate('tanggal_kunjungan', $tanggalPemeriksaan->toDateString())
                    ->where('status', '!=', 'dibatalkan')
                    ->first();
            }

            if ($kunjunganAktif) {
                $sudahAdaDiKunjungan = Pemeriksaan::where('anak_id', $data['anak_id'])
                    ->where('kunjungan_id', $kunjunganAktif->id)
                    ->exists();
                $data['kunjungan_id'] = $sudahAdaDiKunjungan ? null : $kunjunganAktif->id;
            } else {
                $data['kunjungan_id'] = null;
            }
        }

        /*
        |--------------------------------------------------------------------------
        | Upload Foto
        |--------------------------------------------------------------------------
        */

        if ($request->hasFile('foto')) {
            $data['foto'] = $request->file('foto')
                ->store('pemeriksaan', 'local');
        }

        /*
        |--------------------------------------------------------------------------
        | Status Awal
        |--------------------------------------------------------------------------
        */

        $data['status_validasi'] = 'menunggu';
        if (empty($data['status_gizi'])) {
            $data['status_gizi'] = 'normal';
        }
        if (empty($data['klasifikasi_kondisi'])) {
            $data['klasifikasi_kondisi'] = match ($data['status_gizi']) {
                'buruk' => 'berisiko',
                'kurang' => 'dalam_pemantauan',
                default => 'normal',
            };
        }

        /*
        |--------------------------------------------------------------------------
        | Simpan Pemeriksaan
        |--------------------------------------------------------------------------
        */

        $pemeriksaan = Pemeriksaan::create($data);

        /*
        |--------------------------------------------------------------------------
        | Simpan Hasil Checklist KIA (jika dikirim dari aplikasi Kader)
        |--------------------------------------------------------------------------
        */

        if (!empty($checklistItems)) {
            foreach ($checklistItems as $item) {
                \App\Models\HasilChecklist::create([
                    'pemeriksaan_id' => $pemeriksaan->id,
                    'kategori' => $item['kategori'],
                    'pertanyaan' => $item['pertanyaan'],
                    'hasil' => $item['hasil'],
                    'catatan' => $item['catatan'] ?? null,
                ]);
            }
        }

        /*
        |--------------------------------------------------------------------------
        | Otomatisasi Status Kunjungan Jika Semua Anak Sasaran Sudah Diperiksa
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->kunjungan_id) {
            $kunjunganRef = Kunjungan::find($pemeriksaan->kunjungan_id);
            if ($kunjunganRef && $kunjunganRef->status === 'terjadwal') {
                $totalSasaran = Anak::dipantau()
                    ->where('posyandu_id', $kunjunganRef->posyandu_id)
                    ->count();
                $sudahDiperiksa = Pemeriksaan::where('kunjungan_id', $kunjunganRef->id)
                    ->distinct('anak_id')
                    ->count('anak_id');

                if ($totalSasaran > 0 && $sudahDiperiksa >= $totalSasaran) {
                    $kunjunganRef->update(['status' => 'selesai']);
                }
            }
        }

        /*
        |--------------------------------------------------------------------------
        | Load Relasi
        |--------------------------------------------------------------------------
        */

        $pemeriksaan->load([
            'anak',
            'kader',
            'kunjungan',
            'hasilChecklist',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Data pemeriksaan berhasil disimpan dan menunggu validasi Bidan.',
            'data' => $pemeriksaan,
        ], 201);
    }

    public function show(
        Request $request,
        Pemeriksaan $pemeriksaan
    ) {
        $user = $request->user();

        /*
        |--------------------------------------------------------------------------
        | Kader hanya dapat melihat pemeriksaannya sendiri
        |--------------------------------------------------------------------------
        */

        if (
            $user->role === 'kader' &&
            $pemeriksaan->kader_id !== $user->id
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke pemeriksaan ini.',
            ], 403);
        }

        $pemeriksaan->load([
            'anak',
            'kader',
            'kunjungan',
            'validasi',
            'diagnosis',
            'tindakLanjut',
            'hasilChecklist',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Detail pemeriksaan berhasil diambil.',
            'data' => $pemeriksaan,
        ]);
    }

    public function update(
        Request $request,
        Pemeriksaan $pemeriksaan
    ) {
        /*
        |--------------------------------------------------------------------------
        | Hanya Kader
        |--------------------------------------------------------------------------
        */

        $user = $request->user();

        if ($user->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Kader yang dapat mengubah pemeriksaan.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Pastikan Pemeriksaan Milik Kader yang Login
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->kader_id !== $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak dapat mengubah pemeriksaan milik Kader lain.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Pemeriksaan yang Sudah Divalidasi Tidak Dapat Diubah
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->status_validasi !== 'menunggu') {
            return response()->json([
                'success' => false,
                'message' => 'Pemeriksaan yang sudah divalidasi tidak dapat diubah.',
            ], 422);
        }

        $data = $request->validate([
            'berat_badan' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'tinggi_badan' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'lingkar_kepala' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'lila' => [
                'nullable',
                'numeric',
                'min:0',
            ],

            'foto' => [
                'nullable',
                'file',
                'mimes:jpg,jpeg,png,webp',
                'max:5120',
            ],

            'latitude' => [
                'nullable',
                'numeric',
                'between:-90,90',
            ],

            'longitude' => [
                'nullable',
                'numeric',
                'between:-180,180',
            ],
        ]);

        /*
        |--------------------------------------------------------------------------
        | Upload Foto Baru
        |--------------------------------------------------------------------------
        */

        if ($request->hasFile('foto')) {
            if ($pemeriksaan->foto) {
                Storage::disk('local')->delete($pemeriksaan->foto);
                Storage::disk('public')->delete($pemeriksaan->foto);
            }

            $data['foto'] = $request->file('foto')
                ->store('pemeriksaan', 'local');
        }

        /*
        |--------------------------------------------------------------------------
        | Update
        |--------------------------------------------------------------------------
        */

        $pemeriksaan->update($data);

        $pemeriksaan->load([
            'anak',
            'kader',
            'kunjungan',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Data pemeriksaan berhasil diperbarui.',
            'data' => $pemeriksaan,
        ]);
    }

    public function destroy(
        Request $request,
        Pemeriksaan $pemeriksaan
    ) {
        /*
        |--------------------------------------------------------------------------
        | Hanya Kader
        |--------------------------------------------------------------------------
        */

        $user = $request->user();

        if ($user->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Kader yang dapat menghapus pemeriksaan.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Pastikan Pemeriksaan Milik Kader yang Login
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->kader_id !== $user->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak dapat menghapus pemeriksaan milik Kader lain.',
            ], 403);
        }

        /*
        |--------------------------------------------------------------------------
        | Pemeriksaan yang Sudah Divalidasi Tidak Dapat Dihapus
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->status_validasi !== 'menunggu') {
            return response()->json([
                'success' => false,
                'message' => 'Pemeriksaan yang sudah divalidasi tidak dapat dihapus.',
            ], 422);
        }

        /*
        |--------------------------------------------------------------------------
        | Hapus Foto
        |--------------------------------------------------------------------------
        */

        if ($pemeriksaan->foto) {
            Storage::disk('local')->delete($pemeriksaan->foto);
            Storage::disk('public')->delete($pemeriksaan->foto);
        }

        /*
        |--------------------------------------------------------------------------
        | Hapus Checklist Terkait & Pemeriksaan
        |--------------------------------------------------------------------------
        */

        $pemeriksaan->hasilChecklist()->delete();
        $pemeriksaan->delete();

        return response()->json([
            'success' => true,
            'message' => 'Data pemeriksaan berhasil dihapus.',
        ]);
    }
}