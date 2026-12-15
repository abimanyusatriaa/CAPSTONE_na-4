<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Kalurahan;
use Illuminate\Http\Request;

class WilayahController extends Controller
{
    /**
     * GET /api/wilayah
     * Mengembalikan struktur lengkap wilayah (kalurahan, dusun, posyandu)
     * untuk digunakan seluruh dropdown di aplikasi.
     * Terautentikasi untuk semua role.
     */
    public function index(Request $request)
    {
        $kalurahans = Kalurahan::with([
            'dusuns' => function ($q) {
                $q->orderBy('nama')->with('posyandus:id');
            },
            'posyandus' => function ($q) {
                $q->orderBy('nama_posyandu')->with('dusuns:id');
            },
        ])->orderBy('nama')->get();

        $data = $kalurahans->map(function (Kalurahan $kal) {
            return [
                'id' => $kal->id,
                'nama' => $kal->nama,
                'mode_posyandu' => $kal->mode_posyandu,
                'dusun' => $kal->dusuns->map(function ($d) {
                    return [
                        'id' => $d->id,
                        'kalurahan_id' => $d->kalurahan_id,
                        'nama' => $d->nama,
                        'posyandu_ids' => $d->posyandus->pluck('id')->values()->all(),
                    ];
                })->values()->all(),
                'posyandu' => $kal->posyandus->map(function ($p) use ($kal) {
                    return [
                        'id' => $p->id,
                        'kalurahan_id' => $p->kalurahan_id,
                        'nama' => $p->nama_posyandu,
                        'keterangan_wilayah' => $p->keterangan_wilayah,
                        'label' => "{$p->nama_posyandu} ({$kal->nama})",
                        'dusun_ids' => $p->dusuns->pluck('id')->values()->all(),
                    ];
                })->values()->all(),
            ];
        })->values()->all();

        return response()->json([
            'success' => true,
            'message' => 'Data wilayah berhasil diambil.',
            'data' => $data,
        ]);
    }
}
