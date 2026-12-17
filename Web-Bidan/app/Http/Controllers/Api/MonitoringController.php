<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Imunisasi;
use App\Models\Pemeriksaan;
use App\Models\Vaksin;
use Carbon\Carbon;
use Illuminate\Http\Request;

class MonitoringController extends Controller
{
    /**
     * Menampilkan daftar monitoring seluruh anak (hanya anak <= 200 bulan).
     * Dilengkapi ringkasan status gizi terakhir dan indikator vaksin,
     * serta diurutkan agar anak yang bermasalah (gizi buruk / vaksin terlewat) muncul paling atas.
     */
    public function index(Request $request)
    {
        $user = $request->user();
        $now = Carbon::now();

        $query = Anak::dipantau()
            ->with([
                'posyandu.kalurahan',
                'pemeriksaan' => function ($q) {
                    $q->orderByDesc('tanggal_pemeriksaan');
                },
                'imunisasi.vaksin',
            ]);

        // Filter Posyandu
        if ($user->role === 'kader' && $user->posyandu_id) {
            $query->where('posyandu_id', $user->posyandu_id);
        } elseif ($request->filled('posyandu_id')) {
            $query->where('posyandu_id', $request->posyandu_id);
        }

        // Filter Kalurahan
        if ($user->role !== 'kader' && $request->filled('kalurahan_id')) {
            $kalId = $request->kalurahan_id;
            $query->whereHas('posyandu', fn ($qp) => $qp->where('kalurahan_id', $kalId));
        }

        // Pencarian Nama / Orang Tua
        if ($request->filled('search')) {
            $s = $request->search;
            $query->where(function ($q) use ($s) {
                $q->where('nama', 'like', "%{$s}%")
                  ->orWhere('nama_orang_tua', 'like', "%{$s}%")
                  ->orWhereHas('posyandu', fn($qp) => $qp->where('nama_posyandu', 'like', "%{$s}%"));
            });
        }

        $allVaksins = Vaksin::all();
        $wajibVaksins = $allVaksins->where('jenis', 'wajib');

        $anaks = $query->orderByDesc('created_at')->orderByDesc('id')->get();

        $mapped = $anaks->map(function ($anak) use ($now, $wajibVaksins) {
            $usiaBulan = (int) $anak->usia_bulan;

            // 1. Data Gizi Terakhir
            $lastPem = $anak->pemeriksaan->first();
            $statusGizi = $lastPem?->status_gizi ?: 'belum_diukur';
            $bbTerakhir = $lastPem?->berat_badan ? number_format((float) $lastPem->berat_badan, 1, ',', '') : null;
            $tbTerakhir = $lastPem?->tinggi_badan ? number_format((float) $lastPem->tinggi_badan, 1, ',', '') : null;
            $tglUkurTerakhir = $lastPem?->tanggal_pemeriksaan ? $lastPem->tanggal_pemeriksaan->format('Y-m-d') : null;

            // 2. Evaluasi Status Vaksin Wajib
            $imunMap = $anak->imunisasi->keyBy('vaksin_id');

            $wajibSudah = 0;
            $wajibTerlewat = 0;
            $wajibDitunda = 0;
            $wajibSegera = 0;
            $wajibHarus = 0;

            foreach ($wajibVaksins as $v) {
                $im = $imunMap->get($v->id);

                if ($usiaBulan >= $v->usia_ideal_bulan) {
                    $wajibHarus++;
                }

                if ($im && $im->status === 'sudah') {
                    $wajibSudah++;
                } elseif ($im && $im->status === 'ditunda') {
                    $wajibDitunda++;
                } else {
                    // Belum ada atau belum diberikan
                    if ($usiaBulan > ($v->usia_ideal_bulan + 1)) {
                        $wajibTerlewat++;
                    } elseif ($usiaBulan >= $v->usia_ideal_bulan) {
                        $wajibSegera++;
                    }
                }
            }

            // Persentase capaian vaksin sesuai target usia
            $vaksinPersen = 100;
            if ($wajibHarus > 0) {
                $vaksinPersen = min(100, (int) round(($wajibSudah / $wajibHarus) * 100));
            }

            // Indikator Teks Vaksin
            $vaksinStatusTeks = 'Lengkap';
            $vaksinBadgeClass = 'badge-success';

            if ($wajibTerlewat > 0) {
                $vaksinStatusTeks = "{$wajibTerlewat} terlewat";
                $vaksinBadgeClass = 'badge-danger'; // MERAH untuk vaksin wajib terlewat
            } elseif ($wajibDitunda > 0) {
                $vaksinStatusTeks = "{$wajibDitunda} ditunda";
                $vaksinBadgeClass = 'badge-warning'; // KUNING/AMBER untuk vaksin ditunda
            } elseif ($wajibSegera > 0) {
                $vaksinStatusTeks = "Jatuh tempo";
                $vaksinBadgeClass = 'badge-info';
            }

            // Bobot Prioritas Urutan (Semakin tinggi semakin butuh perhatian Bidan)
            // 3: Gizi Buruk ATAU ada vaksin wajib terlewat
            // 2: Gizi Kurang ATAU ada vaksin ditunda
            // 1: Normal / Lengkap
            $prioritas = 1;
            if ($statusGizi === 'buruk' || $wajibTerlewat > 0) {
                $prioritas = 3;
            } elseif ($statusGizi === 'kurang' || $wajibDitunda > 0) {
                $prioritas = 2;
            }

            // Format usia mudah dibaca
            $thn = (int) floor($usiaBulan / 12);
            $bln = (int) ($usiaBulan % 12);
            $usiaTeks = $thn > 0 ? "{$thn} th {$bln} bln" : "{$bln} bln";

            return [
                'id'                 => $anak->id,
                'nama'               => $anak->nama,
                'nama_orang_tua'     => $anak->nama_orang_tua ?? '—',
                'dusun'              => $anak->dusun ?? '',
                'kelurahan'          => $anak->kelurahan ?? '',
                'jenis_kelamin'      => $anak->jenis_kelamin,
                'posyandu_id'        => $anak->posyandu_id,
                'kalurahan_id'       => $anak->posyandu?->kalurahan_id,
                'nama_posyandu'      => $anak->posyandu?->nama_posyandu ?? '—',
                'nama_posyandu_lengkap' => $anak->posyandu?->nama_lengkap ?? '—',
                'usia_bulan'         => $usiaBulan,
                'usia_teks'          => $usiaTeks,
                'kategori_usia'      => $anak->kategori_usia,
                'status_gizi'        => $statusGizi,
                'klasifikasi_kondisi' => $lastPem?->klasifikasi_kondisi ?? 'normal',
                'is_stunting'        => in_array($lastPem?->klasifikasi_kondisi, ['berisiko', 'stunting']),
                'bb_terakhir'        => $bbTerakhir,
                'tb_terakhir'        => $tbTerakhir,
                'tanggal_ukur_terakhir' => $tglUkurTerakhir,
                'vaksin_wajib_sudah'    => $wajibSudah,
                'vaksin_wajib_harus'    => $wajibHarus,
                'vaksin_wajib_total'    => $wajibVaksins->count(),
                'vaksin_persen'         => $vaksinPersen,
                'vaksin_wajib_terlewat' => $wajibTerlewat,
                'vaksin_wajib_ditunda'  => $wajibDitunda,
                'vaksin_status_teks'    => $vaksinStatusTeks,
                'vaksin_badge_class'    => $vaksinBadgeClass,
                'prioritas'             => $prioritas,
            ];
        });

        // Filter Status Gizi dari request jika ada
        if ($request->filled('status_gizi')) {
            $sg = $request->status_gizi;
            $mapped = $mapped->filter(fn($a) => $a['status_gizi'] === $sg);
        }

        // Filter Stunting dari request jika ada
        if ($request->boolean('stunting') || $request->input('stunting') === '1') {
            $mapped = $mapped->filter(fn($a) => !empty($a['is_stunting']));
        }

        // Filter Status Vaksin dari request jika ada
        if ($request->filled('status_vaksin')) {
            $sv = $request->status_vaksin;
            if ($sv === 'terlewat') {
                $mapped = $mapped->filter(fn($a) => $a['vaksin_wajib_terlewat'] > 0);
            } elseif ($sv === 'ditunda') {
                $mapped = $mapped->filter(fn($a) => $a['vaksin_wajib_ditunda'] > 0);
            } elseif ($sv === 'lengkap') {
                $mapped = $mapped->filter(fn($a) => $a['vaksin_wajib_terlewat'] === 0 && $a['vaksin_wajib_ditunda'] === 0);
            }
        }

        // Urutkan agar data anak terbaru (baru ditambahkan) selalu muncul paling atas
        $sorted = $mapped->sortByDesc('id')->values();

        // Ringkasan untuk kartu atas
        $totalAnak = $sorted->count();
        $totalGiziNormal = $sorted->where('status_gizi', 'normal')->count();
        $totalGiziKurang = $sorted->where('status_gizi', 'kurang')->count();
        $totalGiziBuruk  = $sorted->where('status_gizi', 'buruk')->count();
        $totalVaksinTerlewat = $sorted->where('vaksin_wajib_terlewat', '>', 0)->count();

        return response()->json([
            'success' => true,
            'message' => 'Data monitoring tumbuh kembang berhasil diambil.',
            'ringkasan' => [
                'total_anak'             => $totalAnak,
                'gizi_normal'            => $totalGiziNormal,
                'gizi_kurang'            => $totalGiziKurang,
                'gizi_buruk'             => $totalGiziBuruk,
                'anak_vaksin_terlewat'   => $totalVaksinTerlewat,
            ],
            'data' => $sorted,
        ]);
    }

    /**
     * Menampilkan detail monitoring gizi dan vaksin untuk satu anak.
     */
    public function show(Request $request, $id)
    {
        $now = Carbon::now();

        $anak = Anak::with([
            'posyandu',
            'pemeriksaan.kader',
            'imunisasi.kader',
            'imunisasi.vaksin',
        ])->findOrFail($id);

        $usiaBulan = (int) $anak->usia_bulan;
        $thn = (int) floor($usiaBulan / 12);
        $bln = (int) ($usiaBulan % 12);
        $usiaTeks = $thn > 0 ? "{$thn} th {$bln} bln" : "{$bln} bln";

        // ==========================================
        // A. MONITORING GIZI
        // ==========================================
        $pemeriksaans = $anak->pemeriksaan->sortBy('tanggal_pemeriksaan');
        $lastPem = $pemeriksaans->last();

        $statusGizi = $lastPem?->status_gizi ?: 'belum_diukur';
        $bbTerakhir = $lastPem?->berat_badan ? (float) $lastPem->berat_badan : null;
        $tbTerakhir = $lastPem?->tinggi_badan ? (float) $lastPem->tinggi_badan : null;

        // Keterangan perkembangan gizi
        $keteranganGizi = 'Belum ada data pengukuran pertumbuhan anak.';
        if ($lastPem) {
            if ($statusGizi === 'normal') {
                $keteranganGizi = "Gizi normal: berat badan ({$bbTerakhir} kg) dan tinggi badan ({$tbTerakhir} cm) bertumbuh optimal sesuai standar usianya.";
            } elseif ($statusGizi === 'kurang') {
                $keteranganGizi = "Gizi kurang: tinggi atau berat badan berada di bawah standar usianya ({$bbTerakhir} kg / {$tbTerakhir} cm). Disarankan peningkatan asupan gizi seimbang dan pemantauan berkala.";
            } elseif ($statusGizi === 'buruk') {
                $keteranganGizi = "Gizi buruk: kondisi gawat memerlukan intervensi gizi segera dan rujukan tenaga medis.";
            }
        }

        // Riwayat Pengukuran (urut dari terbaru untuk tabel)
        $riwayatPengukuran = $pemeriksaans->reverse()->values()->map(function ($p) use ($anak) {
            $usiaSaatUkur = '—';
            if ($anak->tanggal_lahir && $p->tanggal_pemeriksaan) {
                $uBln = $anak->tanggal_lahir->diffInMonths($p->tanggal_pemeriksaan);
                $usiaSaatUkur = "{$uBln} bln";
            }

            return [
                'id'                  => $p->id,
                'tanggal'             => $p->tanggal_pemeriksaan ? $p->tanggal_pemeriksaan->format('Y-m-d') : '—',
                'usia_saat_ukur'      => $usiaSaatUkur,
                'berat_badan'         => $p->berat_badan ? number_format((float) $p->berat_badan, 1, ',', '') : '—',
                'tinggi_badan'        => $p->tinggi_badan ? number_format((float) $p->tinggi_badan, 1, ',', '') : '—',
                'lingkar_kepala'      => $p->lingkar_kepala ? number_format((float) $p->lingkar_kepala, 1, ',', '') : '—',
                'lila'                => $p->lila ? number_format((float) $p->lila, 1, ',', '') : '—',
                'status_gizi'         => $p->status_gizi ?? 'normal',
                'kader_nama'          => $p->kader?->name ?? '—',
            ];
        });

        // Titik Data untuk Grafik (urut dari terlama ke terbaru)
        $chartData = [
            'labels' => [],
            'bb'     => [],
            'tb'     => [],
        ];

        foreach ($pemeriksaans as $p) {
            if ($p->tanggal_pemeriksaan) {
                $label = $p->tanggal_pemeriksaan->format('d M Y');
                $chartData['labels'][] = $label;
                $chartData['bb'][] = $p->berat_badan ? (float) $p->berat_badan : null;
                $chartData['tb'][] = $p->tinggi_badan ? (float) $p->tinggi_badan : null;
            }
        }

        // ==========================================
        // B. MONITORING VAKSIN
        // ==========================================
        $vaksins = Vaksin::orderBy('usia_ideal_bulan')->get();
        $imunMap = $anak->imunisasi->keyBy('vaksin_id');

        $jadwalWajib = [];
        $jadwalAnjuran = [];

        $cntWajibSudah = 0;
        $cntWajibTerlewat = 0;
        $cntWajibDitunda = 0;
        $cntWajibSegera = 0;

        foreach ($vaksins as $v) {
            $im = $imunMap->get($v->id);

            $status = 'belum_waktunya';
            $badgeColor = 'gray'; // 'green', 'amber', 'red', 'yellow', 'gray'
            $statusLabel = 'Belum Waktunya';
            $alasan = null;
            $tglPemberian = null;
            $petugas = null;

            if ($im && $im->status === 'sudah') {
                $status = 'sudah';
                $badgeColor = 'green';
                $statusLabel = 'Sudah Diberikan';
                $tglPemberian = $im->tanggal_pemberian ? $im->tanggal_pemberian->format('Y-m-d') : null;
                $petugas = $im->kader?->name ?? 'Bidan/Petugas';

                if ($v->jenis === 'wajib') $cntWajibSudah++;
            } elseif ($im && $im->status === 'ditunda') {
                $status = 'ditunda';
                $badgeColor = 'yellow';
                $statusLabel = 'Ditunda';
                $alasan = $im->alasan;

                if ($v->jenis === 'wajib') $cntWajibDitunda++;
            } else {
                // Belum diberikan
                if ($usiaBulan > ($v->usia_ideal_bulan + 1)) {
                    $status = 'terlewat';
                    // Merah untuk wajib, amber untuk anjuran
                    $badgeColor = ($v->jenis === 'wajib') ? 'red' : 'amber';
                    $statusLabel = 'Terlewat';

                    if ($v->jenis === 'wajib') $cntWajibTerlewat++;
                } elseif ($usiaBulan >= $v->usia_ideal_bulan) {
                    $status = 'segera';
                    $badgeColor = 'amber';
                    $statusLabel = 'Jatuh Tempo Bulan Ini';

                    if ($v->jenis === 'wajib') $cntWajibSegera++;
                } else {
                    $status = 'belum_waktunya';
                    $badgeColor = 'gray';
                    $statusLabel = 'Belum Waktunya';
                }
            }

            $vaksinItem = [
                'vaksin_id'         => $v->id,
                'nama'              => $v->nama,
                'jenis'             => $v->jenis,
                'usia_ideal_bulan'  => (int) $v->usia_ideal_bulan,
                'usia_maks_bulan'   => $v->usia_maks_bulan ? (int) $v->usia_maks_bulan : null,
                'keterangan'        => $v->keterangan,
                'status'            => $status,
                'badge_color'       => $badgeColor,
                'status_label'      => $statusLabel,
                'tanggal_pemberian' => $tglPemberian,
                'petugas'           => $petugas,
                'alasan'            => $alasan,
                'imunisasi_id'      => $im?->id,
            ];

            if ($v->jenis === 'wajib') {
                $jadwalWajib[] = $vaksinItem;
            } else {
                $jadwalAnjuran[] = $vaksinItem;
            }
        }

        $cntWajibHarus = 0;
        foreach ($vaksins->where('jenis', 'wajib') as $vw) {
            if ($usiaBulan >= $vw->usia_ideal_bulan) {
                $cntWajibHarus++;
            }
        }
        $persenUsia = $cntWajibHarus > 0 ? min(100, (int) round(($cntWajibSudah / $cntWajibHarus) * 100)) : 100;
        $persenTotal = count($jadwalWajib) > 0 ? min(100, (int) round(($cntWajibSudah / count($jadwalWajib)) * 100)) : 0;

        return response()->json([
            'success' => true,
            'message' => 'Detail monitoring gizi dan vaksin berhasil diambil.',
            'data' => [
                'anak' => [
                    'id'            => $anak->id,
                    'nama'          => $anak->nama,
                    'jenis_kelamin' => $anak->jenis_kelamin,
                    'tanggal_lahir' => $anak->tanggal_lahir ? $anak->tanggal_lahir->format('Y-m-d') : null,
                    'usia_bulan'    => $usiaBulan,
                    'usia_teks'     => $usiaTeks,
                    'kategori_usia' => $anak->kategori_usia,
                    'posyandu_id'   => $anak->posyandu_id,
                    'nama_posyandu' => $anak->posyandu?->nama_posyandu ?? '—',
                    'kelurahan'     => $anak->posyandu?->kelurahan ?? $anak->kelurahan ?? '—',
                    'dusun'         => $anak->dusun ?? $anak->posyandu?->dusun ?? '—',
                    'nama_orang_tua' => $anak->nama_orang_tua ?? '—',
                    'telepon_orang_tua' => $anak->no_telepon_orang_tua ?? '—',
                ],
                'gizi' => [
                    'status_terkini'     => $statusGizi,
                    'bb_terakhir'        => $bbTerakhir,
                    'tb_terakhir'        => $tbTerakhir,
                    'keterangan'         => $keteranganGizi,
                    'riwayat_pengukuran' => $riwayatPengukuran,
                    'chart_data'         => $chartData,
                ],
                'vaksin' => [
                    'ringkasan' => [
                        'total_wajib'     => count($jadwalWajib),
                        'wajib_sudah'     => $cntWajibSudah,
                        'wajib_harus'     => $cntWajibHarus,
                        'persen_usia'     => $persenUsia,
                        'persen_total'    => $persenTotal,
                        'wajib_terlewat'  => $cntWajibTerlewat,
                        'wajib_ditunda'   => $cntWajibDitunda,
                        'wajib_segera'    => $cntWajibSegera,
                        'total_anjuran'   => count($jadwalAnjuran),
                    ],
                    'jadwal_wajib'   => $jadwalWajib,
                    'jadwal_anjuran' => $jadwalAnjuran,
                ],
            ],
        ]);
    }

    /**
     * Mencatat pemberian vaksin pada anak.
     */
    public function catatImunisasi(Request $request)
    {
        $messages = [
            'anak_id.required'           => 'Data anak wajib dipilih.',
            'anak_id.exists'             => 'Data anak tidak ditemukan.',
            'vaksin_id.required'         => 'Vaksin wajib dipilih.',
            'vaksin_id.exists'           => 'Vaksin tidak ditemukan.',
            'tanggal_pemberian.required' => 'Tanggal pemberian vaksin wajib diisi.',
            'tanggal_pemberian.date'     => 'Format tanggal pemberian tidak valid.',
        ];

        $data = $request->validate([
            'anak_id'           => ['required', 'exists:anaks,id'],
            'vaksin_id'         => ['required', 'exists:vaksins,id'],
            'tanggal_pemberian' => ['required', 'date'],
        ], $messages);

        $imunisasi = Imunisasi::updateOrCreate(
            [
                'anak_id'   => $data['anak_id'],
                'vaksin_id' => $data['vaksin_id'],
            ],
            [
                'status'            => 'sudah',
                'tanggal_pemberian' => $data['tanggal_pemberian'],
                'kader_id'          => $request->user()?->id,
                'alasan'            => null,
            ]
        );

        return response()->json([
            'success' => true,
            'message' => 'Pemberian vaksin berhasil dicatat.',
            'data'    => $imunisasi->load(['vaksin', 'kader']),
        ]);
    }

    /**
     * Mencatat penundaan vaksin pada anak (alasan wajib diisi).
     */
    public function tundaImunisasi(Request $request)
    {
        $messages = [
            'anak_id.required'   => 'Data anak wajib dipilih.',
            'anak_id.exists'     => 'Data anak tidak ditemukan.',
            'vaksin_id.required' => 'Vaksin wajib dipilih.',
            'vaksin_id.exists'   => 'Vaksin tidak ditemukan.',
            'alasan.required'    => 'Alasan penundaan vaksin wajib diisi.',
            'alasan.min'         => 'Alasan penundaan minimal 3 karakter (misal: "Anak sedang demam").',
        ];

        $data = $request->validate([
            'anak_id'   => ['required', 'exists:anaks,id'],
            'vaksin_id' => ['required', 'exists:vaksins,id'],
            'alasan'    => ['required', 'string', 'min:3'],
        ], $messages);

        $imunisasi = Imunisasi::updateOrCreate(
            [
                'anak_id'   => $data['anak_id'],
                'vaksin_id' => $data['vaksin_id'],
            ],
            [
                'status'            => 'ditunda',
                'alasan'            => $data['alasan'],
                'tanggal_pemberian' => null,
                'kader_id'          => $request->user()?->id,
            ]
        );

        return response()->json([
            'success' => true,
            'message' => 'Penundaan vaksin berhasil dicatat.',
            'data'    => $imunisasi->load(['vaksin', 'kader']),
        ]);
    }
}
