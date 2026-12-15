<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Kunjungan;
use App\Models\Pemeriksaan;
use App\Models\User;
use Carbon\Carbon;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;

class KaderController extends Controller
{
    public function index(Request $request)
    {
        $user = $request->user();
        $now = Carbon::now();
        $batasBawahLahir = $now->copy()->subMonths(60)->startOfDay();

        // 1. Subquery Kunjungan Bulan Ini (status selain dibatalkan)
        $subKunjungan = Kunjungan::selectRaw('COUNT(*)')
            ->whereColumn('kunjungans.kader_id', 'users.id')
            ->whereYear('kunjungans.tanggal_kunjungan', $now->year)
            ->whereMonth('kunjungans.tanggal_kunjungan', $now->month)
            ->where('kunjungans.status', '!=', 'dibatalkan');

        // 2. Subquery Balita Ditangani (anak berbeda usia 0-59 bulan)
        $subBalita = Pemeriksaan::selectRaw('COUNT(DISTINCT pemeriksaans.anak_id)')
            ->join('anaks', 'anaks.id', '=', 'pemeriksaans.anak_id')
            ->whereColumn('pemeriksaans.kader_id', 'users.id')
            ->whereNull('anaks.deleted_at')
            ->where('anaks.tanggal_lahir', '>=', $batasBawahLahir)
            ->where('anaks.tanggal_lahir', '<=', $now);

        $query = User::where('role', 'kader')
            ->with([
                'posyandu:id,kalurahan_id,nama_posyandu,keterangan_wilayah,kelurahan,dusun',
                'posyandu.kalurahan:id,nama,mode_posyandu',
            ])
            ->select([
                'users.id',
                'users.name',
                'users.email',
                'users.role',
                'users.posyandu_id',
                'users.nik',
                'users.no_telepon',
                'users.alamat',
                'users.status_aktif',
                'users.wilayah_kerja',
                'users.tanggal_bergabung',
                'users.created_at',
                'users.updated_at',
            ])
            ->selectSub($subKunjungan, 'kunjungan_bulan_ini')
            ->selectSub($subBalita, 'balita_ditangani');

        // Kader hanya dapat melihat data Kader di Posyandu-nya sendiri
        if ($user->role === 'kader') {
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

        // Filter Status Aktif
        if ($request->filled('status_aktif')) {
            $query->where('status_aktif', $request->status_aktif);
        }

        // Pencarian nama / NIK / email
        if ($request->filled('search')) {
            $search = $request->search;

            $query->where(function ($q) use ($search) {
                $q->where('name', 'like', "%{$search}%")
                    ->orWhere('nik', 'like', "%{$search}%")
                    ->orWhere('email', 'like', "%{$search}%");
            });
        }

        // Pengurutan (default: terbaru ditambahkan paling atas)
        $sort = $request->input('sort', 'terbaru');
        match ($sort) {
            'kunjungan_desc' => $query->orderByDesc('kunjungan_bulan_ini')->orderByDesc('id'),
            'kunjungan_asc'  => $query->orderBy('kunjungan_bulan_ini')->orderBy('name'),
            'nama_asc'       => $query->orderBy('name'),
            'nama_desc'      => $query->orderByDesc('name'),
            'balita_desc'    => $query->orderByDesc('balita_ditangani')->orderByDesc('id'),
            default          => $query->orderByDesc('created_at')->orderByDesc('id'),
        };

        $perPage = min(max((int) $request->input('per_page', 100), 1), 100);
        $paginator = $query->paginate($perPage);
        $kaders = $paginator->getCollection();

        // Kartu ringkasan agregat
        $activeKaders = $kaders->where('status_aktif', 'aktif');
        $totalAktif = $activeKaders->count();
        $avgKunjungan = $totalAktif > 0 ? round($activeKaders->avg('kunjungan_bulan_ini'), 1) : 0;
        $belumBerkunjung = $activeKaders->where('kunjungan_bulan_ini', 0)->count();

        return response()->json([
            'success' => true,
            'message' => 'Data Kader berhasil diambil.',
            'data' => $kaders->values(),
            'pagination' => [
                'current_page' => $paginator->currentPage(),
                'per_page' => $paginator->perPage(),
                'total' => $paginator->total(),
                'last_page' => $paginator->lastPage(),
            ],
            'ringkasan' => [
                'total_kader_aktif' => $totalAktif,
                'rata_rata_kunjungan' => $avgKunjungan,
                'kader_belum_berkunjung' => $belumBerkunjung,
            ],
        ]);
    }

    public function store(Request $request)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menambahkan Kader.',
            ], 403);
        }

        $messages = [
            'nik.required' => 'NIK wajib diisi.',
            'nik.digits'   => 'NIK harus berupa 16 digit angka.',
            'nik.unique'   => 'NIK sudah terdaftar dalam sistem.',
            'email.unique' => 'Alamat email sudah terdaftar.',
        ];

        $data = $request->validate([
            'name'              => ['required', 'string', 'max:255'],
            'email'             => ['required', 'email', 'max:255', 'unique:users,email'],
            'nik'               => ['required', 'digits:16', 'unique:users,nik'],
            'no_telepon'        => ['required', 'string', 'max:20'],
            'alamat'            => ['nullable', 'string'],
            'posyandu_id'       => ['required', 'exists:posyandus,id'],
            'wilayah_kerja'     => ['required', 'string', 'max:255'],
            'tanggal_bergabung' => ['required', 'date'],
            'status_aktif'      => ['required', 'in:aktif,tidak_aktif'],
            'password'          => ['required', 'string', 'min:8'],
        ], $messages);

        $data['role'] = 'kader';
        $data['password'] = Hash::make($data['password']);

        $kader = User::create($data);
        $kader->load('posyandu');

        return response()->json([
            'success' => true,
            'message' => 'Kader berhasil ditambahkan.',
            'data' => $kader,
        ], 201);
    }

    public function show(Request $request, User $kader)
    {
        $user = $request->user();

        if ($kader->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Data user yang diminta bukan Kader.',
            ], 404);
        }

        if ($user->role === 'kader' && $user->posyandu_id !== $kader->posyandu_id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke Kader ini.',
            ], 403);
        }

        $now = Carbon::now();
        $batasBawahLahir = $now->copy()->subMonths(60)->startOfDay();

        $kader->load('posyandu');

        // Tambahkan atribut kunjungan bulan ini dan balita ditangani
        $kader->setAttribute('kunjungan_bulan_ini', $kader->kunjungan()
            ->whereYear('tanggal_kunjungan', $now->year)
            ->whereMonth('tanggal_kunjungan', $now->month)
            ->where('status', '!=', 'dibatalkan')
            ->count());

        $kader->setAttribute('balita_ditangani', $kader->pemeriksaan()
            ->whereHas('anak', function ($q) use ($batasBawahLahir, $now) {
                $q->where('tanggal_lahir', '>=', $batasBawahLahir)
                  ->where('tanggal_lahir', '<=', $now);
            })
            ->distinct('anak_id')
            ->count('anak_id'));

        return response()->json([
            'success' => true,
            'message' => 'Detail Kader berhasil diambil.',
            'data' => $kader,
        ]);
    }

    public function update(Request $request, User $kader)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah Kader.',
            ], 403);
        }

        if ($kader->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Data user yang diminta bukan Kader.',
            ], 404);
        }

        $messages = [
            'nik.required' => 'NIK wajib diisi.',
            'nik.digits'   => 'NIK harus berupa 16 digit angka.',
            'nik.unique'   => 'NIK sudah terdaftar dalam sistem.',
            'email.unique' => 'Alamat email sudah terdaftar.',
        ];

        $data = $request->validate([
            'name'              => ['required', 'string', 'max:255'],
            'email'             => ['required', 'email', 'max:255', 'unique:users,email,' . $kader->id],
            'nik'               => ['required', 'digits:16', 'unique:users,nik,' . $kader->id],
            'no_telepon'        => ['required', 'string', 'max:20'],
            'alamat'            => ['nullable', 'string'],
            'posyandu_id'       => ['required', 'exists:posyandus,id'],
            'wilayah_kerja'     => ['required', 'string', 'max:255'],
            'tanggal_bergabung' => ['required', 'date'],
            'status_aktif'      => ['required', 'in:aktif,tidak_aktif'],
            'password'          => ['nullable', 'string', 'min:8'],
        ], $messages);

        if (empty($data['password'])) {
            unset($data['password']);
        } else {
            $data['password'] = Hash::make($data['password']);
        }

        $kader->update($data);
        $kader->load('posyandu');

        return response()->json([
            'success' => true,
            'message' => 'Data Kader berhasil diperbarui.',
            'data' => $kader,
        ]);
    }

    public function resetPassword(Request $request, User $kader)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mereset kata sandi.',
            ], 403);
        }

        $newPassword = $request->input('password', 'password123');
        $kader->update(['password' => Hash::make($newPassword)]);

        return response()->json([
            'success' => true,
            'message' => 'Kata sandi kader berhasil direset menjadi "' . $newPassword . '".',
        ]);
    }

    public function toggleStatus(Request $request, User $kader)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah status Kader.',
            ], 403);
        }

        $newStatus = $kader->status_aktif === 'aktif' ? 'tidak_aktif' : 'aktif';
        $kader->update(['status_aktif' => $newStatus]);

        $label = $newStatus === 'aktif' ? 'diaktifkan' : 'dinonaktifkan';

        return response()->json([
            'success' => true,
            'message' => "Kader {$kader->name} berhasil {$label}.",
            'data' => $kader->fresh()->load('posyandu'),
        ]);
    }

    public function destroy(Request $request, User $kader)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menghapus Kader.',
            ], 403);
        }

        if ($kader->role !== 'kader') {
            return response()->json([
                'success' => false,
                'message' => 'Data user yang diminta bukan Kader.',
            ], 404);
        }

        if ($kader->pemeriksaan()->exists()) {
            return response()->json([
                'success' => false,
                'message' => 'Kader tidak dapat dihapus karena sudah memiliki data pemeriksaan.',
            ], 422);
        }

        if ($kader->kunjungan()->exists()) {
            return response()->json([
                'success' => false,
                'message' => 'Kader tidak dapat dihapus karena sudah memiliki jadwal kunjungan.',
            ], 422);
        }

        $kader->delete();

        return response()->json([
            'success' => true,
            'message' => 'Kader berhasil dihapus.',
        ]);
    }
}
