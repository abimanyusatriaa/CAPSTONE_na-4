<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Dusun;
use App\Models\Posyandu;
use App\Services\WilayahValidator;
use Carbon\Carbon;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Storage;
use Illuminate\Validation\Rule;

class AnakController extends Controller
{
    public function index(Request $request)
    {
        $user = $request->user();

        $query = Anak::select([
            'id',
            'posyandu_id',
            'dusun_id',
            'nama',
            'jenis_kelamin',
            'tanggal_lahir',
            'nama_orang_tua',
            'no_telepon_orang_tua',
            'kelurahan',
            'dusun',
            'rt',
            'rw',
            'foto',
            'created_at',
            'updated_at',
        ])->with([
            'posyandu:id,kalurahan_id,nama_posyandu,keterangan_wilayah,kelurahan,dusun',
            'posyandu.kalurahan:id,nama,mode_posyandu',
            'dusunRef:id,kalurahan_id,nama',
            'pemeriksaan' => function ($q) {
                $q->select([
                    'id',
                    'anak_id',
                    'tanggal_pemeriksaan',
                    'berat_badan',
                    'tinggi_badan',
                    'status_validasi',
                    'klasifikasi_kondisi',
                    'status_gizi',
                ])->orderByDesc('tanggal_pemeriksaan');
            },
        ]);

        // Default: hanya anak dalam rentang usia pemantauan (<= 200 bulan).
        // Parameter arsip:
        //  - arsip=only: hanya anak di atas batas usia (> 200 bulan)
        //  - arsip=1 / true / include_arsip=1: tampilkan semua termasuk yang di atas batas usia
        //  - default: hanya anak yang dipantau (<= 200 bulan)
        if ($request->input('arsip') === 'only') {
            $query->where('tanggal_lahir', '<', Carbon::now()->subMonths(200));
        } elseif (!$request->boolean('arsip') && !$request->boolean('include_arsip') && $request->input('arsip') !== '1') {
            $query->dipantau();
        }

        // Kader dan Bidan dapat melihat daftar anak
        if ($user->role === 'kader' && $user->posyandu_id) {
            $query->where('posyandu_id', $user->posyandu_id);
        }

        // Filter Posyandu hanya digunakan oleh Bidan / Admin
        if (in_array($user->role, ['bidan', 'admin']) && $request->filled('posyandu_id')) {
            $query->where('posyandu_id', $request->posyandu_id);
        }

        // Filter Kalurahan
        if (in_array($user->role, ['bidan', 'admin']) && $request->filled('kalurahan_id')) {
            $kalId = $request->kalurahan_id;
            $query->whereHas('posyandu', fn ($q) => $q->where('kalurahan_id', $kalId));
        }

        if ($request->filled('search')) {
            $search = $request->search;

            $query->where(function ($q) use ($search) {
                $q->where('nama', 'like', "%{$search}%")
                    ->orWhere('nama_orang_tua', 'like', "%{$search}%");
            });
        }

        $perPage = min(max((int) $request->input('per_page', 100), 1), 100);
        $paginator = $query->orderByDesc('created_at')->orderByDesc('id')->paginate($perPage);
        $anaks = $paginator->getCollection();

        // Append computed fields for frontend consumption
        $anaks->each(function ($anak) {
            $latestPemeriksaan = $anak->pemeriksaan->where('status_validasi', 'disetujui')->first()
                ?? $anak->pemeriksaan->first();

            $anak->setAttribute('pemeriksaan_terakhir', $latestPemeriksaan?->tanggal_pemeriksaan);
            $anak->setAttribute('klasifikasi_kondisi', $latestPemeriksaan?->klasifikasi_kondisi);
            $anak->setAttribute('status_gizi_terakhir', $latestPemeriksaan?->status_gizi ?: ($latestPemeriksaan ? 'normal' : null));
            $anak->setAttribute('bb_terakhir', $latestPemeriksaan ? (float) $latestPemeriksaan->berat_badan : null);
            $anak->setAttribute('tb_terakhir', $latestPemeriksaan ? (float) $latestPemeriksaan->tinggi_badan : null);
            $anak->setAttribute('tanggal_ukur_terakhir', $latestPemeriksaan?->tanggal_pemeriksaan?->format('Y-m-d H:i:s'));

            // Sembunyikan relasi nested pemeriksaan yang panjang agar response ringkas dan cepat diparsing
            $anak->unsetRelation('pemeriksaan');
        });

        // Filter status_gizi jika ada query param
        if ($request->filled('status_gizi')) {
            $sg = $request->status_gizi;
            $anaks = $anaks->filter(function ($a) use ($sg) {
                if ($sg === 'belum' || $sg === 'belum_diukur') {
                    return empty($a->status_gizi_terakhir);
                }
                return $a->status_gizi_terakhir === $sg;
            })->values();
        }

        // Filter kategori_usia jika ada query param
        if ($request->filled('kategori_usia')) {
            $ku = $request->kategori_usia;
            $anaks = $anaks->filter(function ($a) use ($ku) {
                return $a->kategori_usia === $ku;
            })->values();
        }

        return response()->json([
            'success' => true,
            'message' => 'Data anak berhasil diambil.',
            'data' => $anaks->values(),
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
        $user = $request->user();

        // Bidan dan Kader diizinkan menambahkan data anak
        if (!in_array($user->role, ['bidan', 'kader', 'admin'])) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki hak akses untuk menambahkan data anak.',
            ], 403);
        }

        // Jika user adalah kader dan posyandu_id tidak disertakan dalam request,
        // gunakan posyandu_id milik kader tersebut
        if ($user->role === 'kader' && !$request->filled('posyandu_id')) {
            $request->merge(['posyandu_id' => $user->posyandu_id]);
        }

        // Resolusi dusun_id dari input modern atau teks lama (kelurahan/dusun)
        $resolvedWilayah = $this->resolveWilayahInput($request);
        if (!$resolvedWilayah['ok']) {
            $firstMsg = collect($resolvedWilayah['errors'])->flatten()->first();
            return response()->json([
                'success' => false,
                'message' => $firstMsg,
                'errors' => $resolvedWilayah['errors'],
            ], 422);
        }

        $data = $request->validate([
            'posyandu_id' => ['required', 'exists:posyandus,id'],
            'dusun_id' => ['nullable', 'exists:dusuns,id'],
            'nama' => ['required', 'string', 'max:255'],
            'jenis_kelamin' => ['required', 'in:Laki-laki,Perempuan'],
            'tanggal_lahir' => ['required', 'date', 'before_or_equal:today'],
            'nama_orang_tua' => ['required', 'string', 'max:255'],
            'no_telepon_orang_tua' => ['nullable', 'string', 'max:20'],
            'kelurahan' => ['nullable', 'string', 'max:255'],
            'dusun' => ['nullable', 'string', 'max:255'],
            'rt' => ['nullable', 'string', 'max:3'],
            'rw' => ['nullable', 'string', 'max:3'],
            'foto' => ['nullable', 'file', 'mimes:jpg,jpeg,png,webp', 'max:2048'],
        ], [
            'posyandu_id.required' => 'Posyandu wajib dipilih.',
            'posyandu_id.exists' => 'Posyandu yang dipilih tidak ditemukan.',
            'dusun_id.exists' => 'Dusun yang dipilih tidak ditemukan.',
            'tanggal_lahir.before_or_equal' => 'Tanggal lahir anak tidak boleh melebihi hari ini.',
        ]);

        $data['dusun_id'] = $resolvedWilayah['dusun']->id;
        $data['kelurahan'] = $resolvedWilayah['kalurahan']->nama;
        $data['dusun'] = $resolvedWilayah['dusun']->nama;

        if ($request->hasFile('foto')) {
            $data['foto'] = $request->file('foto')
                ->store('anak', 'local');
        }

        $anak = Anak::create($data);

        $anak->load(['posyandu.kalurahan', 'dusunRef']);

        return response()->json([
            'success' => true,
            'message' => 'Data anak berhasil ditambahkan.',
            'data' => $anak,
        ], 201);
    }

    public function show(Request $request, Anak $anak)
    {
        $user = $request->user();

        // Kader hanya dapat melihat anak dari Posyandu-nya
        if (
            $user->role === 'kader' &&
            $anak->posyandu_id !== $user->posyandu_id
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke data anak ini.',
            ], 403);
        }

        $anak->load([
            'posyandu.kalurahan',
            'dusunRef',
            'pemeriksaan' => function ($q) {
                $q->orderByDesc('tanggal_pemeriksaan');
            },
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Detail data anak berhasil diambil.',
            'data' => $anak,
        ]);
    }

    public function update(Request $request, Anak $anak)
    {
        // Hanya Bidan yang dapat memperbarui data anak
        if ($request->user()->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat memperbarui data anak.',
            ], 403);
        }

        $resolvedWilayah = $this->resolveWilayahInput($request);
        if (!$resolvedWilayah['ok']) {
            $firstMsg = collect($resolvedWilayah['errors'])->flatten()->first();
            return response()->json([
                'success' => false,
                'message' => $firstMsg,
                'errors' => $resolvedWilayah['errors'],
            ], 422);
        }

        $data = $request->validate([
            'posyandu_id' => ['required', 'exists:posyandus,id'],
            'dusun_id' => ['nullable', 'exists:dusuns,id'],
            'nama' => ['required', 'string', 'max:255'],
            'jenis_kelamin' => ['required', 'in:Laki-laki,Perempuan'],
            'tanggal_lahir' => ['required', 'date', 'before_or_equal:today'],
            'nama_orang_tua' => ['required', 'string', 'max:255'],
            'no_telepon_orang_tua' => ['nullable', 'string', 'max:20'],
            'kelurahan' => ['nullable', 'string', 'max:255'],
            'dusun' => ['nullable', 'string', 'max:255'],
            'rt' => ['nullable', 'string', 'max:3'],
            'rw' => ['nullable', 'string', 'max:3'],
            'foto' => ['nullable', 'file', 'mimes:jpg,jpeg,png,webp', 'max:2048'],
        ], [
            'posyandu_id.required' => 'Posyandu wajib dipilih.',
            'posyandu_id.exists' => 'Posyandu yang dipilih tidak ditemukan.',
            'dusun_id.exists' => 'Dusun yang dipilih tidak ditemukan.',
            'tanggal_lahir.before_or_equal' => 'Tanggal lahir anak tidak boleh melebihi hari ini.',
        ]);

        $data['dusun_id'] = $resolvedWilayah['dusun']->id;
        $data['kelurahan'] = $resolvedWilayah['kalurahan']->nama;
        $data['dusun'] = $resolvedWilayah['dusun']->nama;

        if ($request->hasFile('foto')) {
            if ($anak->foto) {
                Storage::disk('local')->delete($anak->foto);
                Storage::disk('public')->delete($anak->foto);
            }

            $data['foto'] = $request->file('foto')
                ->store('anak', 'local');
        }

        $anak->update($data);

        $anak->load(['posyandu.kalurahan', 'dusunRef']);

        return response()->json([
            'success' => true,
            'message' => 'Data anak berhasil diperbarui.',
            'data' => $anak,
        ]);
    }

    /**
     * Resolusi dusun_id & posyandu_id dari input request.
     * Mendukung dusun_id (utama) dan fallback teks lama kelurahan/dusun yang cocok persis dengan master.
     */
    private function resolveWilayahInput(Request $request): array
    {
        $posyandu = $request->filled('posyandu_id')
            ? Posyandu::find($request->input('posyandu_id'))
            : null;

        if (!$posyandu) {
            return [
                'ok' => false,
                'errors' => ['posyandu_id' => ['Posyandu wajib dipilih dari daftar wilayah resmi.']],
            ];
        }

        if ($request->filled('dusun_id')) {
            $dusun = Dusun::with(['kalurahan', 'posyandus'])->find($request->input('dusun_id'));
            if (!$dusun) {
                return [
                    'ok' => false,
                    'errors' => ['dusun_id' => ['Dusun yang dipilih tidak ditemukan dalam daftar wilayah resmi.']],
                ];
            }

            // Jika klien lama juga mengirim teks kelurahan, pastikan cocok
            if ($request->filled('kelurahan')) {
                $kelText = trim((string) $request->input('kelurahan'));
                if ($dusun->kalurahan && mb_strtolower($kelText) !== mb_strtolower($dusun->kalurahan->nama)) {
                    return [
                        'ok' => false,
                        'errors' => ['kelurahan' => ["Kalurahan \"{$kelText}\" tidak sesuai dengan dusun yang dipilih ({$dusun->kalurahan->nama})."]],
                    ];
                }
            }

            return WilayahValidator::validateAnakWilayah($dusun, $posyandu);
        }

        // Fallback untuk klien lama yang mengirim teks kelurahan/dusun
        if ($request->filled('dusun') || $request->filled('kelurahan')) {
            $resolved = WilayahValidator::resolveDusunFromText(
                $request->input('kelurahan'),
                $request->input('dusun')
            );

            if (!$resolved['ok']) {
                return $resolved;
            }

            return WilayahValidator::validateAnakWilayah($resolved['dusun'], $posyandu);
        }

        return [
            'ok' => false,
            'errors' => ['dusun_id' => ['Dusun wajib dipilih dari daftar wilayah resmi.']],
        ];
    }

    public function destroy(Request $request, Anak $anak)
    {
        // Hanya Bidan yang dapat menghapus data anak
        if ($request->user()->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menghapus data anak.',
            ], 403);
        }

        if ($anak->pemeriksaan()->exists()) {
            return response()->json([
                'success' => false,
                'message' => 'Data anak tidak dapat dihapus karena sudah memiliki data pemeriksaan.',
            ], 422);
        }

        if ($anak->foto) {
            Storage::disk('local')->delete($anak->foto);
            Storage::disk('public')->delete($anak->foto);
        }

        $anak->delete();

        return response()->json([
            'success' => true,
            'message' => 'Data anak berhasil dihapus.',
        ]);
    }
}