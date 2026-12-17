<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Kunjungan;
use App\Models\Pemeriksaan;
use App\Models\Posyandu;
use App\Models\TindakLanjut;
use App\Models\User;
use Illuminate\Http\Request;

class DashboardController extends Controller
{
    public function index(Request $request)
    {
        $user = $request->user();

        if (!in_array($user->role, ['bidan', 'admin'])) {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan dan Admin yang dapat mengakses dashboard.',
            ], 403);
        }

        $totalAnak = Anak::dipantau()->count();

        $totalKader = User::where('role', 'kader')
            ->where('status_aktif', 'aktif')
            ->count();

        $totalKunjungan = Kunjungan::where('status', 'terjadwal')->count();

        $totalPemeriksaan = Pemeriksaan::count();

        $menungguValidasi = Pemeriksaan::where(
            'status_validasi',
            'menunggu'
        )->count();

        $pemeriksaanDisetujui = Pemeriksaan::where(
            'status_validasi',
            'disetujui'
        )->count();

        $pemeriksaanDitolak = Pemeriksaan::where(
            'status_validasi',
            'ditolak'
        )->count();

        $totalTindakLanjut = TindakLanjut::count();

        $tindakLanjutAktif = TindakLanjut::whereIn(
            'status',
            ['direncanakan', 'berjalan']
        )->count();

        $statusDiagnosis = [
            'sehat' => 0,
            'sakit' => 0,
            'kurang_gizi' => 0,
            'perlu_penanganan' => 0,
            'kondisi_gawat' => 0,
        ];

        $diagnosis = \App\Models\Diagnosis::selectRaw(
            'status, COUNT(*) as total'
        )
            ->groupBy('status')
            ->get();

        foreach ($diagnosis as $item) {
            $statusDiagnosis[$item->status] = $item->total;
        }

        $kunjunganTerbaru = Kunjungan::with([
            'posyandu',
            'kader',
        ])
            ->latest('tanggal_kunjungan')
            ->limit(5)
            ->get();

        $pemeriksaanTerbaru = Pemeriksaan::with([
            'anak',
            'kader',
        ])
            ->latest('tanggal_pemeriksaan')
            ->limit(5)
            ->get();

        return response()->json([
            'success' => true,
            'message' => 'Data dashboard berhasil diambil.',
            'data' => [
                'total_anak' => $totalAnak,
                'total_kader' => $totalKader,
                'total_kunjungan' => $totalKunjungan,
                'total_pemeriksaan' => $totalPemeriksaan,
                'total_pemeriksaan_menunggu' => $menungguValidasi,
                'pemeriksaan_disetujui' => $pemeriksaanDisetujui,
                'pemeriksaan_ditolak' => $pemeriksaanDitolak,
                'total_tindak_lanjut' => $totalTindakLanjut,
                'tindak_lanjut_aktif' => $tindakLanjutAktif,

                'status_diagnosis' => $statusDiagnosis,

                'kunjungan_terbaru' => $kunjunganTerbaru,

                'pemeriksaan_terbaru' => $pemeriksaanTerbaru,
                'peta' => $this->getPetaData(),
            ],
        ]);
    }

    /**
     * Endpoint khusus ringkasan peta sebaran posyandu dan status gizi.
     */
    public function peta(Request $request)
    {
        $user = $request->user();
        if (!in_array($user->role, ['bidan', 'admin'])) {
            return response()->json([
                'success' => false,
                'message' => 'Hanya Bidan dan Admin yang dapat mengakses data peta.',
            ], 403);
        }

        $dataPeta = $this->getPetaData();

        return response()->json([
            'success' => true,
            'message' => 'Data sebaran gizi posyandu berhasil diambil.',
            'data'    => $dataPeta,
        ]);
    }

    /**
     * Menghitung data sebaran gizi per posyandu berdasarkan pemeriksaan terakhir anak.
     */
    public function getPetaData(): array
    {
        $posyandus = Posyandu::with([
            'kalurahan:id,nama,mode_posyandu',
            'anak' => function ($q) {
                $q->dipantau()->with([
                    'pemeriksaan' => function ($qp) {
                        $qp->orderByDesc('tanggal_pemeriksaan');
                    }
                ]);
            }
        ])->get();

        $items = [];
        $totalAnakSemua = 0;
        $totalNormalSemua = 0;
        $totalKurangSemua = 0;
        $totalBurukSemua = 0;
        $totalBelumSemua = 0;
        $totalPosyanduTerpetakan = 0;

        foreach ($posyandus as $p) {
            $totalAnak = $p->anak->count();
            $cntNormal = 0;
            $cntKurang = 0;
            $cntBuruk = 0;
            $cntBelumDiukur = 0;
            $bbList = [];
            $tbList = [];

            foreach ($p->anak as $anak) {
                $lastPem = $anak->pemeriksaan->first();
                if (!$lastPem) {
                    $cntBelumDiukur++;
                    continue;
                }

                $sg = strtolower($lastPem->status_gizi ?? '');
                if ($sg === 'normal') {
                    $cntNormal++;
                } elseif ($sg === 'kurang') {
                    $cntKurang++;
                } elseif ($sg === 'buruk') {
                    $cntBuruk++;
                } else {
                    $cntBelumDiukur++;
                }

                if ($lastPem->berat_badan) {
                    $bbList[] = (float) $lastPem->berat_badan;
                }
                if ($lastPem->tinggi_badan) {
                    $tbList[] = (float) $lastPem->tinggi_badan;
                }
            }

            $avgBB = count($bbList) > 0 ? round(array_sum($bbList) / count($bbList), 1) : null;
            $avgTB = count($tbList) > 0 ? round(array_sum($tbList) / count($tbList), 1) : null;

            $totalTerukur = $cntNormal + $cntKurang + $cntBuruk;
            $basisTotal = $totalTerukur > 0 ? $totalTerukur : $totalAnak;
            $pctBuruk = $basisTotal > 0 ? ($cntBuruk / $basisTotal) : 0;
            $pctKurangBuruk = $basisTotal > 0 ? (($cntKurang + $cntBuruk) / $basisTotal) : 0;

            // Aturan warna:
            // Merah jika gizi buruk >= 2 anak ATAU >= 10% anak di posyandu itu;
            // Kuning jika (kurang + buruk) >= 20%;
            // Selain itu hijau.
            $statusWarna = 'hijau';
            if ($cntBuruk >= 2 || $pctBuruk >= 0.10) {
                $statusWarna = 'merah';
            } elseif ($pctKurangBuruk >= 0.20) {
                $statusWarna = 'kuning';
            }

            $hasCoordinates = (!is_null($p->latitude) && !is_null($p->longitude));
            if ($hasCoordinates) {
                $totalPosyanduTerpetakan++;
            }

            $items[] = [
                'id'              => $p->id,
                'kalurahan_id'    => $p->kalurahan_id,
                'nama_posyandu'   => $p->nama_posyandu,
                'nama_lengkap'    => $p->nama_lengkap,
                'alamat'          => $p->alamat,
                'dusun'           => $p->dusun,
                'kelurahan'       => $p->kalurahan?->nama ?? $p->kelurahan,
                'kecamatan'       => $p->kecamatan,
                'latitude'        => $p->latitude ? (float) $p->latitude : null,
                'longitude'       => $p->longitude ? (float) $p->longitude : null,
                'has_coordinates' => $hasCoordinates,
                'total_anak'      => $totalAnak,
                'total_terukur'   => $totalTerukur,
                'gizi_normal'     => $cntNormal,
                'gizi_kurang'     => $cntKurang,
                'gizi_buruk'      => $cntBuruk,
                'belum_diukur'    => $cntBelumDiukur,
                'rata_rata_bb'    => $avgBB,
                'rata_rata_tb'    => $avgTB,
                'status_warna'    => $statusWarna,
            ];

            $totalAnakSemua += $totalAnak;
            $totalNormalSemua += $cntNormal;
            $totalKurangSemua += $cntKurang;
            $totalBurukSemua += $cntBuruk;
            $totalBelumSemua += $cntBelumDiukur;
        }

        return [
            'ringkasan' => [
                'total_posyandu'            => count($posyandus),
                'total_posyandu_terpetakan' => $totalPosyanduTerpetakan,
                'total_anak'                => $totalAnakSemua,
                'total_gizi_normal'         => $totalNormalSemua,
                'total_gizi_kurang'         => $totalKurangSemua,
                'total_gizi_buruk'          => $totalBurukSemua,
                'total_belum_diukur'        => $totalBelumSemua,
            ],
            'posyandu'  => $items,
        ];
    }
}