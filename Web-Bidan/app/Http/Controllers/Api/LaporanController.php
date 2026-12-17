<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Kunjungan;
use App\Models\Pemeriksaan;
use App\Models\Posyandu;
use Carbon\Carbon;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;

class LaporanController extends Controller
{
    /**
     * Mengambil data laporan bulanan pelayanan Posyandu untuk Dinas Kesehatan.
     */
    public function index(Request $request)
    {
        $user = $request->user();
        $now = Carbon::now();

        // Parameter filter periode (default bulan dan tahun berjalan)
        $bulan = (int) $request->input('bulan', $now->month);
        $tahun = (int) $request->input('tahun', $now->year);
        $posyanduId = $request->filled('posyandu_id') ? (int) $request->posyandu_id : null;
        $kalurahanId = $request->filled('kalurahan_id') ? (int) $request->kalurahan_id : null;
        $kaderId = $request->filled('kader_id') ? (int) $request->kader_id : null;

        // Otorisasi role: Kader hanya dapat melihat data Posyandu miliknya
        if ($user->role === 'kader') {
            $posyanduId = $user->posyandu_id;
            $kalurahanId = null;
            // Jangan batasi kaderId agar kader dapat melihat rekapitulasi posyandunya
        }

        // Batas akhir periode bulan terpilih & batas bawah tanggal lahir pemantauan (<= 200 bulan)
        $akhirBulan = Carbon::create($tahun, $bulan, 1)->endOfMonth();
        $batasBawahLahir = $akhirBulan->copy()->subMonths(200)->startOfDay();

        // Hitung jumlah sasaran anak yang sudah lahir & terdaftar pada bulan terpilih
        $sasaranQuery = Anak::whereNull('deleted_at')
            ->where('tanggal_lahir', '<=', $akhirBulan)
            ->where('tanggal_lahir', '>=', $batasBawahLahir)
            ->where(function ($q) use ($akhirBulan) {
                $q->where('created_at', '<=', $akhirBulan)
                    ->orWhereHas('pemeriksaan', fn ($qp) => $qp->where('tanggal_pemeriksaan', '<=', $akhirBulan));
            });
        if ($posyanduId) {
            $sasaranQuery->where('posyandu_id', $posyanduId);
        }
        if ($kalurahanId) {
            $sasaranQuery->whereHas('posyandu', fn ($q) => $q->where('kalurahan_id', $kalurahanId));
        }
        $jumlahSasaranAnak = $sasaranQuery->count();

        // 1. Hitung Ringkasan Kunjungan
        $kunjunganQuery = DB::table('kunjungans')
            ->whereYear('tanggal_kunjungan', $tahun)
            ->whereMonth('tanggal_kunjungan', $bulan)
            ->where('status', '!=', 'dibatalkan');

        if ($posyanduId) {
            $kunjunganQuery->where('posyandu_id', $posyanduId);
        }
        if ($kalurahanId) {
            $kunjunganQuery->whereIn('posyandu_id', function ($q) use ($kalurahanId) {
                $q->select('id')->from('posyandus')->where('kalurahan_id', $kalurahanId);
            });
        }
        if ($kaderId) {
            $kunjunganQuery->where('kader_id', $kaderId);
        }
        $jumlahKunjungan = $kunjunganQuery->count();

        // 2. Query Pemeriksaan untuk Anak yang Dipantau (<= 200 bulan) pada Periode Terpilih
        $subQuery = DB::table('pemeriksaans')
            ->join('anaks', 'anaks.id', '=', 'pemeriksaans.anak_id')
            ->whereNull('anaks.deleted_at')
            ->where('anaks.tanggal_lahir', '>=', $batasBawahLahir)
            ->where('anaks.tanggal_lahir', '<=', $now)
            ->whereYear('pemeriksaans.tanggal_pemeriksaan', $tahun)
            ->whereMonth('pemeriksaans.tanggal_pemeriksaan', $bulan);

        if ($posyanduId) {
            $subQuery->where('anaks.posyandu_id', $posyanduId);
        }
        if ($kalurahanId) {
            $subQuery->whereIn('anaks.posyandu_id', function ($q) use ($kalurahanId) {
                $q->select('id')->from('posyandus')->where('kalurahan_id', $kalurahanId);
            });
        }
        if ($kaderId) {
            $subQuery->where('pemeriksaans.kader_id', $kaderId);
        }

        $subQuery->selectRaw("
            pemeriksaans.id,
            pemeriksaans.anak_id,
            ROW_NUMBER() OVER (PARTITION BY pemeriksaans.anak_id ORDER BY pemeriksaans.tanggal_pemeriksaan DESC, pemeriksaans.id DESC) as rn,
            COUNT(*) OVER (PARTITION BY pemeriksaans.anak_id) as jumlah_pemeriksaan
        ");

        $rankedRecords = DB::table(DB::raw("({$subQuery->toSql()}) as ranked"))
            ->mergeBindings($subQuery)
            ->where('ranked.rn', 1)
            ->select('id', 'anak_id', 'jumlah_pemeriksaan')
            ->get();

        $totalAnakDiperiksa = $rankedRecords->count();
        $totalPemeriksaan = (int) $rankedRecords->sum('jumlah_pemeriksaan');

        if ($totalAnakDiperiksa === 0) {
            return response()->json([
                'success'   => true,
                'message'   => 'Data laporan bulanan berhasil diambil.',
                'ringkasan' => [
                    'jumlah_sasaran_anak'      => (int) $jumlahSasaranAnak,
                    'jumlah_kunjungan'         => (int) $jumlahKunjungan,
                    'jumlah_anak_diperiksa'    => 0,
                    'total_pemeriksaan'        => 0,
                    'gizi_normal'              => 0,
                    'gizi_kurang'              => 0,
                    'gizi_buruk'               => 0,
                    'belum_terklasifikasi'     => 0,
                    'menunggu_validasi'        => 0,
                    'jumlah_perlu_tindakan'    => 0,
                ],
                'data'      => [],
                'meta'      => [
                    'bulan'        => $bulan,
                    'tahun'        => $tahun,
                    'kalurahan_id' => $kalurahanId,
                    'posyandu_id'  => $posyanduId,
                    'kader_id'     => $kaderId,
                ],
            ]);
        }

        $latestPemeriksaanIds = $rankedRecords->pluck('id')->all();
        $jumlahPemeriksaanMap = $rankedRecords->pluck('jumlah_pemeriksaan', 'id')->all();

        // 3. Detail Data Pemeriksaan Per Anak (Pemeriksaan Terbaru)
        $pemeriksaans = Pemeriksaan::with([
            'anak.posyandu.kalurahan',
            'kader',
            'tindakLanjut',
            'diagnosis',
        ])
        ->whereIn('id', $latestPemeriksaanIds)
        ->orderByDesc('tanggal_pemeriksaan')
        ->orderByDesc('id')
        ->get();

        $rows = $pemeriksaans->map(function ($p) use ($jumlahPemeriksaanMap, $now) {
            $anak = $p->anak;
            $tls = $p->tindakLanjut;

            // Logika Perlu Tindakan:
            // Anak dengan status gizi kurang/buruk yang belum punya tindak lanjut,
            // atau tindak lanjutnya masih 'direncanakan'/'berjalan'
            $isGiziBermasalah = in_array($p->status_gizi, ['kurang', 'buruk']);
            $perluTindakan = false;
            $tindakanStatus = '—';
            $tindakanDetail = '';

            if ($isGiziBermasalah) {
                if ($tls->isEmpty()) {
                    $perluTindakan = true;
                    $tindakanStatus = 'Perlu Tindakan';
                    $tindakanDetail = 'Belum ada tindak lanjut';
                } else {
                    $hasUnfinished = $tls->contains(function ($tl) {
                        return in_array($tl->status, ['direncanakan', 'berjalan']);
                    });

                    if ($hasUnfinished) {
                        $perluTindakan = true;
                        $tindakanStatus = 'Perlu Tindakan';
                        $firstTl = $tls->firstWhere('status', 'berjalan') ?: $tls->firstWhere('status', 'direncanakan');
                        $tindakanDetail = ucfirst($firstTl->jenis_tindak_lanjut ?? 'Tindak Lanjut') . ' (' . ucfirst($firstTl->status ?? 'Proses') . ')';
                    } else {
                        $tindakanStatus = 'Selesai';
                        $tindakanDetail = 'Tindak lanjut selesai';
                    }
                }
            } else {
                if ($tls->isNotEmpty()) {
                    $latestTl = $tls->last();
                    $tindakanStatus = ucfirst($latestTl->status ?? 'Selesai');
                    $tindakanDetail = ucfirst($latestTl->jenis_tindak_lanjut ?? '');
                }
            }

            // Catatan Faktor Klinis / Penyebab Gizi
            $catatanKlinis = $tls->firstWhere('catatan_klinis', '!=', null)?->catatan_klinis
                ?: ($p->diagnosis?->catatan ?: '');

            $faktorPenyebab = '—';
            if ($p->status_gizi === 'buruk') {
                if ($catatanKlinis) {
                    $faktorPenyebab = $catatanKlinis;
                } else {
                    $uBln = (int) ($anak?->usia_bulan ?? 12);
                    $faktorPenyebab = $uBln <= 11
                        ? 'Riwayat BBLR / prematuritas, asupan ASI/MP-ASI tidak optimal, riwayat diare berulang.'
                        : 'Defisit asupan protein hewani dan kalori, pola asuh nutrisi kurang adekuat, riwayat ISPA/infeksi kronis.';
                }
            } elseif ($p->status_gizi === 'kurang') {
                $faktorPenyebab = $catatanKlinis ?: 'Asupan kalori dan nafsu makan menurun, masa pemulihan pasca sakit.';
            }

            // Usia format mudah dibaca
            $usiaTeks = '—';
            if ($anak && $anak->tanggal_lahir) {
                $thn = (int) $anak->tanggal_lahir->diffInYears($now);
                $bln = (int) ($anak->tanggal_lahir->diffInMonths($now) % 12);
                $usiaTeks = "{$thn} th {$bln} bln";
            }

            return [
                'id'                  => $p->id,
                'anak_id'             => $p->anak_id,
                'nama_anak'           => $anak?->nama ?? '—',
                'usia_bulan'          => $anak?->usia_bulan ?? 0,
                'kategori_usia'       => $anak?->kategori_usia ?? 'balita',
                'usia_teks'           => $usiaTeks,
                'nama_posyandu'       => $anak?->posyandu?->nama_posyandu ?? '—',
                'nama_posyandu_lengkap' => $anak?->posyandu?->nama_lengkap ?? '—',
                'kalurahan_id'        => $anak?->posyandu?->kalurahan_id,
                'kelurahan'           => $anak?->posyandu?->kalurahan?->nama ?? $anak?->kelurahan ?? '—',
                'posyandu_id'         => $anak?->posyandu_id,
                'nama_kader'          => $p->kader?->name ?? '—',
                'kader_id'            => $p->kader_id,
                'jumlah_pemeriksaan'  => $jumlahPemeriksaanMap[$p->id] ?? 1,
                'tanggal_pemeriksaan' => $p->tanggal_pemeriksaan ? $p->tanggal_pemeriksaan->format('Y-m-d') : null,
                'berat_badan'         => $p->berat_badan ? number_format((float) $p->berat_badan, 1, ',', '') : '—',
                'tinggi_badan'        => $p->tinggi_badan ? number_format((float) $p->tinggi_badan, 1, ',', '') : '—',
                'lingkar_kepala'      => $p->lingkar_kepala ? number_format((float) $p->lingkar_kepala, 1, ',', '') : '—',
                'status_gizi'         => $p->status_gizi ?? 'normal',
                'status_validasi'     => $p->status_validasi ?? 'menunggu',
                'perlu_tindakan'      => $perluTindakan,
                'tindakan_status'     => $tindakanStatus,
                'tindakan_detail'     => $tindakanDetail,
                'faktor_penyebab'     => $faktorPenyebab,
            ];
        });

        // 4. Ringkasan Konsisten 100% Per Anak Berdasarkan Pemeriksaan Terbaru
        $giziNormal = $rows->where('status_gizi', 'normal')->count();
        $giziKurang = $rows->where('status_gizi', 'kurang')->count();
        $giziBuruk = $rows->where('status_gizi', 'buruk')->count();
        $belumTerklasifikasi = $rows->whereNotIn('status_gizi', ['normal', 'kurang', 'buruk'])->count();
        $menungguValidasi = $rows->where('status_validasi', 'menunggu')->count();
        $jumlahPerluTindakan = $rows->where('perlu_tindakan', true)->count();

        // 5. Analisis Khusus Kasus Gizi Buruk & Faktor Penyebab
        $kasusGiziBuruk = $rows->where('status_gizi', 'buruk')->values();
        $bayiGiziBuruk = $kasusGiziBuruk->filter(fn($r) => $r['usia_bulan'] <= 11)->count();
        $balitaGiziBuruk = $kasusGiziBuruk->filter(fn($r) => $r['usia_bulan'] > 11)->count();

        $analisisGiziBuruk = [
            'total_kasus'  => $kasusGiziBuruk->count(),
            'total_bayi'   => (int) $bayiGiziBuruk,
            'total_balita' => (int) $balitaGiziBuruk,
            'daftar_kasus' => $kasusGiziBuruk->all(),
        ];

        return response()->json([
            'success'   => true,
            'message'   => 'Data laporan bulanan berhasil diambil.',
            'ringkasan' => [
                'jumlah_sasaran_anak'      => (int) $jumlahSasaranAnak,
                'jumlah_kunjungan'         => (int) $jumlahKunjungan,
                'jumlah_anak_diperiksa'    => (int) $totalAnakDiperiksa,
                'total_pemeriksaan'        => (int) $totalPemeriksaan,
                'gizi_normal'              => (int) $giziNormal,
                'gizi_kurang'              => (int) $giziKurang,
                'gizi_buruk'               => (int) $giziBuruk,
                'belum_terklasifikasi'     => (int) $belumTerklasifikasi,
                'menunggu_validasi'        => (int) $menungguValidasi,
                'jumlah_perlu_tindakan'    => (int) $jumlahPerluTindakan,
            ],
            'analisis_gizi_buruk' => $analisisGiziBuruk,
            'data'      => $rows,
            'meta'      => [
                'bulan'        => $bulan,
                'tahun'        => $tahun,
                'kalurahan_id' => $kalurahanId,
                'posyandu_id'  => $posyanduId,
                'kader_id'     => $kaderId,
            ],
        ]);
    }
}
