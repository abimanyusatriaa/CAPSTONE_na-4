<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Dusun;
use App\Models\Kalurahan;
use App\Models\Posyandu;
use Illuminate\Http\Request;
use Illuminate\Validation\Rule;

class PosyanduController extends Controller
{
    /**
     * Menampilkan daftar Posyandu beserta agregat jumlah kader & anak dipantau.
     */
    public function index(Request $request)
    {
        $user = $request->user();

        $query = Posyandu::with([
            'kalurahan:id,nama,mode_posyandu',
            'dusuns:id,kalurahan_id,nama',
        ])->withCount([
            'users as kader_count' => function ($q) {
                $q->where('role', 'kader');
            },
            'users',
            'anak as anak_dipantau_count' => function ($q) {
                $q->dipantau();
            },
            'anak',
            'anak as stunting_count' => function ($q) {
                $q->whereHas('pemeriksaan', function ($p) {
                    $p->where('klasifikasi_kondisi', 'berisiko');
                });
            },
            'anak as gizi_buruk_count' => function ($q) {
                $q->whereHas('pemeriksaan', function ($p) {
                    $p->where('status_gizi', 'buruk');
                });
            },
        ]);

        if ($user->role === 'kader') {
            $query->where('id', $user->posyandu_id);
        }

        if ($request->filled('kalurahan_id')) {
            $query->where('kalurahan_id', $request->kalurahan_id);
        }

        if ($request->filled('search')) {
            $search = $request->search;
            $query->where(function ($q) use ($search) {
                $q->where('nama_posyandu', 'like', "%{$search}%")
                  ->orWhere('dusun', 'like', "%{$search}%")
                  ->orWhere('kelurahan', 'like', "%{$search}%")
                  ->orWhere('keterangan_wilayah', 'like', "%{$search}%")
                  ->orWhere('nama_pic', 'like', "%{$search}%")
                  ->orWhereHas('kalurahan', fn ($qk) => $qk->where('nama', 'like', "%{$search}%"));
            });
        }

        $posyandus = $query
            ->latest()
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Data Posyandu berhasil diambil.',
            'data' => $posyandus,
        ]);
    }

    /**
     * Menambahkan Posyandu.
     * Hanya Bidan.
     */
    public function store(Request $request)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menambahkan Posyandu.',
            ], 403);
        }

        $data = $request->validate([
            'kalurahan_id'       => ['required', 'exists:kalurahans,id'],
            'nama_posyandu'      => [
                'required',
                'string',
                'max:255',
                Rule::unique('posyandus', 'nama_posyandu')->where(
                    fn ($q) => $q->where('kalurahan_id', $request->input('kalurahan_id'))
                ),
            ],
            'keterangan_wilayah' => ['nullable', 'string', 'max:255'],
            'dusun_ids'          => ['nullable', 'array'],
            'dusun_ids.*'        => ['integer', 'exists:dusuns,id'],
            'alamat'             => ['required', 'string'],
            'dusun'              => ['nullable', 'string', 'max:255'],
            'kelurahan'          => ['nullable', 'string', 'max:255'],
            'kecamatan'          => ['nullable', 'string', 'max:255'],
            'no_telepon'         => ['required', 'string', 'max:20'],
            'nama_pic'           => ['required', 'string', 'max:255'],
            'latitude'           => ['nullable', 'numeric', 'between:-90,90'],
            'longitude'          => ['nullable', 'numeric', 'between:-180,180'],
        ], [
            'kalurahan_id.required' => 'Kalurahan wajib dipilih.',
            'kalurahan_id.exists'   => 'Kalurahan yang dipilih tidak ditemukan.',
            'nama_posyandu.unique'  => 'Nama posyandu sudah terdaftar di kalurahan tersebut.',
        ]);

        $kalurahan = Kalurahan::findOrFail($data['kalurahan_id']);
        $dusunIds = array_values(array_unique($data['dusun_ids'] ?? []));
        unset($data['dusun_ids']);

        $dusunError = $this->validateDusunIds($kalurahan, $dusunIds);
        if ($dusunError) {
            return response()->json([
                'success' => false,
                'message' => $dusunError,
                'errors' => ['dusun_ids' => [$dusunError]],
            ], 422);
        }

        $dusunNames = !empty($dusunIds)
            ? Dusun::whereIn('id', $dusunIds)->orderBy('nama')->pluck('nama')->all()
            : [];

        $data['kelurahan'] = $kalurahan->nama;
        $data['dusun'] = !empty($dusunNames) ? implode(', ', $dusunNames) : ($data['dusun'] ?? null);
        $data['kecamatan'] = $data['kecamatan'] ?: 'Gamping';

        $posyandu = Posyandu::create($data);
        if (!empty($dusunIds)) {
            $posyandu->dusuns()->sync($dusunIds);
        }

        return response()->json([
            'success' => true,
            'message' => 'Posyandu berhasil ditambahkan.',
            'data' => $posyandu->load(['kalurahan:id,nama,mode_posyandu', 'dusuns:id,kalurahan_id,nama']),
        ], 201);
    }

    /**
     * Menampilkan detail Posyandu.
     */
    public function show(Request $request, Posyandu $posyandu)
    {
        $user = $request->user();

        if ($user->role === 'kader' && $user->posyandu_id !== $posyandu->id) {
            return response()->json([
                'success' => false,
                'message' => 'Anda tidak memiliki akses ke Posyandu ini.',
            ], 403);
        }

        $posyandu->load([
            'kalurahan:id,nama,mode_posyandu',
            'dusuns:id,kalurahan_id,nama',
        ])->loadCount([
            'users as kader_count' => function ($q) {
                $q->where('role', 'kader');
            },
            'users',
            'anak as anak_dipantau_count' => function ($q) {
                $q->dipantau();
            },
            'anak',
        ]);

        return response()->json([
            'success' => true,
            'message' => 'Detail Posyandu berhasil diambil.',
            'data' => $posyandu,
        ]);
    }

    /**
     * Mengubah Posyandu.
     * Hanya Bidan.
     */
    public function update(Request $request, Posyandu $posyandu)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat mengubah Posyandu.',
            ], 403);
        }

        $data = $request->validate([
            'kalurahan_id'       => ['required', 'exists:kalurahans,id'],
            'nama_posyandu'      => [
                'required',
                'string',
                'max:255',
                Rule::unique('posyandus', 'nama_posyandu')
                    ->where(fn ($q) => $q->where('kalurahan_id', $request->input('kalurahan_id')))
                    ->ignore($posyandu->id),
            ],
            'keterangan_wilayah' => ['nullable', 'string', 'max:255'],
            'dusun_ids'          => ['nullable', 'array'],
            'dusun_ids.*'        => ['integer', 'exists:dusuns,id'],
            'alamat'             => ['required', 'string'],
            'dusun'              => ['nullable', 'string', 'max:255'],
            'kelurahan'          => ['nullable', 'string', 'max:255'],
            'kecamatan'          => ['nullable', 'string', 'max:255'],
            'no_telepon'         => ['required', 'string', 'max:20'],
            'nama_pic'           => ['required', 'string', 'max:255'],
            'latitude'           => ['nullable', 'numeric', 'between:-90,90'],
            'longitude'          => ['nullable', 'numeric', 'between:-180,180'],
        ], [
            'kalurahan_id.required' => 'Kalurahan wajib dipilih.',
            'kalurahan_id.exists'   => 'Kalurahan yang dipilih tidak ditemukan.',
            'nama_posyandu.unique'  => 'Nama posyandu sudah terdaftar di kalurahan tersebut.',
        ]);

        $kalurahan = Kalurahan::findOrFail($data['kalurahan_id']);
        $dusunIdsProvided = $request->has('dusun_ids');
        $dusunIds = $dusunIdsProvided
            ? array_values(array_unique($data['dusun_ids'] ?? []))
            : $posyandu->dusuns()->pluck('dusuns.id')->all();
        unset($data['dusun_ids']);

        $dusunError = $this->validateDusunIds($kalurahan, $dusunIds);
        if ($dusunError) {
            return response()->json([
                'success' => false,
                'message' => $dusunError,
                'errors' => ['dusun_ids' => [$dusunError]],
            ], 422);
        }

        $dusunNames = !empty($dusunIds)
            ? Dusun::whereIn('id', $dusunIds)->orderBy('nama')->pluck('nama')->all()
            : [];

        $data['kelurahan'] = $kalurahan->nama;
        $data['dusun'] = !empty($dusunNames) ? implode(', ', $dusunNames) : ($data['dusun'] ?? null);
        $data['kecamatan'] = $data['kecamatan'] ?: 'Gamping';

        $posyandu->update($data);
        if ($dusunIdsProvided) {
            $posyandu->dusuns()->sync($dusunIds);
        }

        return response()->json([
            'success' => true,
            'message' => 'Posyandu berhasil diperbarui.',
            'data' => $posyandu->fresh()->load([
                'kalurahan:id,nama,mode_posyandu',
                'dusuns:id,kalurahan_id,nama',
            ])->loadCount([
                'users as kader_count' => function ($q) { $q->where('role', 'kader'); },
                'anak as anak_dipantau_count' => function ($q) { $q->dipantau(); },
            ]),
        ]);
    }

    /**
     * Validasi dusun_ids terhadap kalurahan & mode_posyandu.
     */
    private function validateDusunIds(Kalurahan $kalurahan, array $dusunIds): ?string
    {
        if ($kalurahan->mode_posyandu === 'terikat_dusun' && empty($dusunIds)) {
            return "Untuk Kalurahan {$kalurahan->nama}, minimal satu dusun binaan wajib dipilih.";
        }

        if (!empty($dusunIds)) {
            $foreignCount = Dusun::whereIn('id', $dusunIds)
                ->where('kalurahan_id', '!=', $kalurahan->id)
                ->count();

            if ($foreignCount > 0) {
                return "Semua dusun yang dipilih harus milik Kalurahan {$kalurahan->nama}.";
            }
        }

        return null;
    }

    /**
     * Menghapus Posyandu.
     * Hanya Bidan.
     */
    public function destroy(Request $request, Posyandu $posyandu)
    {
        $user = $request->user();

        if ($user->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan yang dapat menghapus Posyandu.',
            ], 403);
        }

        if (
            $posyandu->users()->exists() ||
            $posyandu->anak()->exists()
        ) {
            return response()->json([
                'success' => false,
                'message' => 'Posyandu tidak dapat dihapus karena masih memiliki data Kader atau Anak.',
            ], 422);
        }

        $posyandu->delete();

        return response()->json([
            'success' => true,
            'message' => 'Posyandu berhasil dihapus.',
        ]);
    }
}
