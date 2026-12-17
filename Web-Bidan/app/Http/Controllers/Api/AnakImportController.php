<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Anak;
use App\Models\Dusun;
use App\Models\Posyandu;
use App\Services\WilayahValidator;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Validator;
use PhpOffice\PhpSpreadsheet\Spreadsheet;
use PhpOffice\PhpSpreadsheet\Writer\Xlsx;
use PhpOffice\PhpSpreadsheet\IOFactory;
use PhpOffice\PhpSpreadsheet\Style\Fill;
use PhpOffice\PhpSpreadsheet\Style\Border;
use PhpOffice\PhpSpreadsheet\Style\Alignment;
use PhpOffice\PhpSpreadsheet\Cell\DataValidation;
use Carbon\Carbon;

class AnakImportController extends Controller
{
    /*
    |--------------------------------------------------------------------------
    | Kolom template Excel (urutan harus konsisten)
    |--------------------------------------------------------------------------
    */
    private const COLUMNS = [
        'A' => 'Nama Lengkap Anak',
        'B' => 'Jenis Kelamin',
        'C' => 'Tanggal Lahir',
        'D' => 'Nama Orang Tua / Wali',
        'E' => 'Nomor Telepon Orang Tua',
        'F' => 'Kalurahan',
        'G' => 'Dusun',
        'H' => 'Nama Posyandu',
        'I' => 'RT',
        'J' => 'RW',
    ];

    /**
     * GET /api/anak/template
     * Download template Excel kosong.
     */
    public function downloadTemplate(Request $request)
    {
        if ($request->user()->role !== 'bidan') {
            abort(403, 'Hanya Bidan yang dapat mengakses fitur ini.');
        }

        $spreadsheet = new Spreadsheet();
        $spreadsheet->getProperties()
            ->setTitle('Template Import Data Anak')
            ->setCreator('SiPosyandu Gamping');

        // ── Sheet 1: Data ────────────────────────────────────────
        $sheet = $spreadsheet->getActiveSheet();
        $sheet->setTitle('Data Anak');

        // Header style
        $headerStyle = [
            'font'      => ['bold' => true, 'color' => ['rgb' => 'FFFFFF'], 'size' => 11],
            'fill'      => ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => '10B981']],
            'alignment' => ['horizontal' => Alignment::HORIZONTAL_CENTER, 'vertical' => Alignment::VERTICAL_CENTER],
            'borders'   => ['allBorders' => ['borderStyle' => Border::BORDER_THIN, 'color' => ['rgb' => 'CCCCCC']]],
        ];

        // Write headers
        foreach (self::COLUMNS as $col => $label) {
            $cell = $col . '1';
            $sheet->setCellValue($cell, $label);
            $sheet->getStyle($cell)->applyFromArray($headerStyle);
            $sheet->getColumnDimension($col)->setAutoSize(true);
        }
        $sheet->getRowDimension(1)->setRowHeight(22);

        // Example row (row 2) — marked as contoh
        $example = [
            'A' => 'Ahmad Fauzi',
            'B' => 'Laki-laki',
            'C' => '15/06/2023',
            'D' => 'Budi Santoso',
            'E' => '08123456789',
            'F' => 'Ambarketawang',
            'G' => 'Gamping Lor',
            'H' => 'Ambarsari',
            'I' => '01',
            'J' => '02',
        ];
        foreach ($example as $col => $val) {
            $sheet->setCellValue($col . '2', $val);
        }

        // Mark example row with light yellow background
        $sheet->getStyle('A2:J2')->applyFromArray([
            'fill' => ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => 'FFFBEB']],
        ]);

        // Format C (Tanggal Lahir) as text to preserve leading zeros / date string
        $sheet->getStyle('C2:C1000')->getNumberFormat()->setFormatCode('@');

        // Format E, I, J as text so leading zeros are kept
        foreach (['E', 'I', 'J'] as $col) {
            $sheet->getStyle($col . '2:' . $col . '1000')->getNumberFormat()->setFormatCode('@');
        }

        // Data validation: Jenis Kelamin dropdown
        $validation = new DataValidation();
        $validation->setType(DataValidation::TYPE_LIST)
            ->setErrorStyle(DataValidation::STYLE_INFORMATION)
            ->setAllowBlank(false)
            ->setShowInputMessage(true)
            ->setShowErrorMessage(true)
            ->setShowDropDown(true)
            ->setFormula1('"Laki-laki,Perempuan"')
            ->setPromptTitle('Jenis Kelamin')
            ->setPrompt('Pilih Laki-laki atau Perempuan.')
            ->setErrorTitle('Input tidak valid')
            ->setError('Hanya boleh Laki-laki atau Perempuan.');
        for ($i = 2; $i <= 1000; $i++) {
            $sheet->getCell("B{$i}")->setDataValidation(clone $validation);
        }

        // Note below headers
        $sheet->setCellValue('A1002', '⚠ CATATAN: Baris ke-2 (warna kuning) adalah contoh, silakan hapus sebelum import. Format Tanggal Lahir: DD/MM/YYYY');
        $sheet->getStyle('A1002')->applyFromArray([
            'font' => ['italic' => true, 'color' => ['rgb' => '92400E'], 'size' => 10],
            'fill' => ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => 'FEF3C7']],
        ]);
        $sheet->mergeCells('A1002:J1002');

        // ── Sheet 2: Petunjuk ────────────────────────────────────
        $guideSheet = $spreadsheet->createSheet();
        $guideSheet->setTitle('Petunjuk');

        $guides = [
            [1, 'PETUNJUK PENGISIAN TEMPLATE IMPORT DATA ANAK', true, '10B981'],
            [2, '', false, null],
            [3, 'KOLOM WAJIB DIISI:', true, null],
            [4, '• Nama Lengkap Anak', false, null],
            [5, '• Jenis Kelamin (Laki-laki / Perempuan)', false, null],
            [6, '• Tanggal Lahir (format: DD/MM/YYYY, contoh: 15/06/2023)', false, null],
            [7, '• Nama Orang Tua / Wali', false, null],
            [8, '• Kalurahan (Ambarketawang / Balecatur)', false, null],
            [9, '• Dusun (harus sesuai daftar dusun resmi pada kalurahan tersebut)', false, null],
            [10, '• Nama Posyandu (harus sesuai nama resmi pada kalurahan tersebut)', false, null],
            [11, '', false, null],
            [12, 'KOLOM OPSIONAL:', true, null],
            [13, '• Nomor Telepon Orang Tua', false, null],
            [14, '• RT (2–3 digit, contoh: 01)', false, null],
            [15, '• RW (2–3 digit, contoh: 02)', false, null],
            [16, '', false, null],
            [17, 'CATATAN PENTING:', true, null],
            [18, '• Hapus baris contoh (baris ke-2 berwarna kuning) sebelum upload.', false, null],
            [19, '• Format tanggal HARUS DD/MM/YYYY. Contoh salah: 2023-06-15, 6/15/2023.', false, null],
            [20, '• Nama Posyandu harus tepat sesuai data yang terdaftar (peka huruf besar-kecil diabaikan).', false, null],
            [21, '• Jangan mengubah nama atau urutan kolom di Sheet "Data Anak".', false, null],
            [22, '• Simpan file dalam format .xlsx sebelum diupload.', false, null],
        ];

        $guideSheet->getColumnDimension('A')->setWidth(80);
        foreach ($guides as [$row, $text, $bold, $bgColor]) {
            $guideSheet->setCellValue("A{$row}", $text);
            $style = ['font' => ['bold' => $bold]];
            if ($bgColor) {
                $style['fill'] = ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => $bgColor]];
                $style['font']['color'] = ['rgb' => 'FFFFFF'];
            }
            $guideSheet->getStyle("A{$row}")->applyFromArray($style);
        }

        // Set active sheet to Data Anak
        $spreadsheet->setActiveSheetIndex(0);

        // Output
        $writer = new Xlsx($spreadsheet);
        ob_start();
        $writer->save('php://output');
        $content = ob_get_clean();

        return response($content, 200, [
            'Content-Type'        => 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
            'Content-Disposition' => 'attachment; filename="Template_Import_Data_Anak_Posyandu.xlsx"',
            'Cache-Control'       => 'max-age=0',
        ]);
    }

    /**
     * POST /api/anak/validate-import
     * Validasi file Excel, kembalikan preview + error list (tidak simpan).
     */
    public function validateImport(Request $request)
    {
        if ($request->user()->role !== 'bidan') {
            return response()->json(['success' => false, 'message' => 'Hanya Bidan yang dapat mengimpor data.'], 403);
        }

        $request->validate([
            'file' => ['required', 'file', 'mimes:xlsx,xls', 'max:5120'],
        ]);

        try {
            $spreadsheet = IOFactory::load($request->file('file')->getPathname());
        } catch (\Exception $e) {
            return response()->json(['success' => false, 'message' => 'File Excel tidak dapat dibaca atau rusak.'], 422);
        }

        $sheet = $spreadsheet->getSheetByName('Data Anak') ?? $spreadsheet->getActiveSheet();
        $rows  = $sheet->toArray(null, true, true, true);

        // Check header row (izinkan header lama "Kelurahan" maupun baru "Kalurahan")
        $expectedHeaders = array_values(self::COLUMNS);
        $actualHeaders   = array_values(array_filter(
            array_map(fn($col) => trim((string)($rows[1][$col] ?? '')), array_keys(self::COLUMNS))
        ));
        $normalizedActual = array_map(
            fn($h) => $h === 'Kelurahan' ? 'Kalurahan' : $h,
            $actualHeaders
        );

        if ($normalizedActual !== $expectedHeaders) {
            return response()->json([
                'success' => false,
                'message' => 'Nama atau urutan kolom tidak sesuai template. Pastikan menggunakan template resmi.',
            ], 422);
        }

        // Load posyandu list grouped by kalurahan_id + lowercase nama_posyandu
        $allPosyandus = Posyandu::with('kalurahan')->get();
        $posyandusByKey = [];
        $posyandusByName = [];
        foreach ($allPosyandus as $p) {
            $nameKey = mb_strtolower(trim($p->nama_posyandu));
            if ($p->kalurahan_id) {
                $posyandusByKey["{$p->kalurahan_id}|{$nameKey}"] = $p;
            }
            $posyandusByName[$nameKey][] = $p;
        }

        // Load existing anak names for duplicate detection
        $existingNames = Anak::pluck('nama')->map(fn($n) => strtolower(trim($n)))->toArray();

        $valid   = [];
        $invalid = [];
        $seenInFile = [];

        $lastRow = $sheet->getHighestRow();

        for ($rowNum = 2; $rowNum <= $lastRow; $rowNum++) {
            $row = $rows[$rowNum] ?? [];

            $get = fn($col) => trim((string)($row[$col] ?? ''));

            $nama          = $get('A');
            $jenisKelamin  = $get('B');
            $tanggalLahir  = $get('C');
            $namaOrangTua  = $get('D');
            $noTelp        = $get('E');
            $kelurahan     = $get('F');
            $dusun         = $get('G');
            $namaPosyandu  = $get('H');
            $rt            = $get('I');
            $rw            = $get('J');

            // Skip totally empty rows (including the example row if left)
            $allValues = array_filter(array_values($row), fn($v) => trim((string)$v) !== '');
            if (empty($allValues)) continue;

            $errors = [];

            // Wajib: Nama
            if (empty($nama)) {
                $errors[] = 'Nama Lengkap Anak wajib diisi';
            }

            // Jenis Kelamin
            if (empty($jenisKelamin)) {
                $errors[] = 'Jenis Kelamin wajib diisi';
            } elseif (!in_array($jenisKelamin, ['Laki-laki', 'Perempuan'])) {
                $errors[] = 'Jenis Kelamin harus "Laki-laki" atau "Perempuan"';
            }

            // Tanggal Lahir
            $parsedDate = null;
            if (empty($tanggalLahir)) {
                $errors[] = 'Tanggal Lahir wajib diisi';
            } else {
                $parsedDate = $this->parseDate($tanggalLahir);
                if ($parsedDate === null) {
                    $errors[] = 'Format Tanggal Lahir tidak valid (gunakan DD/MM/YYYY, contoh: 15/06/2023)';
                } elseif ($parsedDate > now()) {
                    $errors[] = 'Tanggal Lahir tidak boleh di masa depan';
                }
            }

            // Nama Orang Tua
            if (empty($namaOrangTua)) {
                $errors[] = 'Nama Orang Tua / Wali wajib diisi';
            }

            // Kalurahan & Dusun terhadap master wilayah
            $dusunModel = null;
            $kalurahanModel = null;
            if (empty($kelurahan)) $errors[] = 'Kalurahan wajib diisi';
            if (empty($dusun))     $errors[] = 'Dusun wajib diisi';

            if (!empty($kelurahan) && !empty($dusun)) {
                $resolvedDusun = WilayahValidator::resolveDusunFromText($kelurahan, $dusun);
                if (!$resolvedDusun['ok']) {
                    foreach ($resolvedDusun['errors'] as $errList) {
                        foreach ($errList as $errMsg) {
                            $errors[] = $errMsg;
                        }
                    }
                } else {
                    $kalurahanModel = $resolvedDusun['kalurahan'];
                    $dusunModel = $resolvedDusun['dusun'];
                }
            }

            // Posyandu terhadap master (identitas = kalurahan + nama)
            $posyanduId = null;
            $posyanduModel = null;
            if (empty($namaPosyandu)) {
                $errors[] = 'Nama Posyandu wajib diisi';
            } else {
                $pNameKey = mb_strtolower(trim($namaPosyandu));
                if ($kalurahanModel) {
                    $posyanduModel = $posyandusByKey["{$kalurahanModel->id}|{$pNameKey}"] ?? null;
                    if (!$posyanduModel) {
                        $errors[] = "Posyandu \"{$namaPosyandu}\" tidak ditemukan di Kalurahan {$kalurahanModel->nama}.";
                    }
                } else {
                    $matches = $posyandusByName[$pNameKey] ?? [];
                    if (count($matches) === 0) {
                        $errors[] = "Posyandu \"{$namaPosyandu}\" tidak ditemukan dalam daftar posyandu terdaftar.";
                    } elseif (count($matches) > 1) {
                        $errors[] = "Posyandu \"{$namaPosyandu}\" ditemukan di lebih dari satu kalurahan. Pastikan kolom Kalurahan valid.";
                    } else {
                        $posyanduModel = $matches[0];
                    }
                }

                if ($posyanduModel) {
                    $posyanduId = $posyanduModel->id;
                }
            }

            // Validasi kombinasi dusun <-> posyandu (terutama mode terikat_dusun)
            if ($dusunModel && $posyanduModel) {
                $combo = WilayahValidator::validateAnakWilayah($dusunModel, $posyanduModel);
                if (!$combo['ok']) {
                    foreach ($combo['errors'] as $errList) {
                        foreach ($errList as $errMsg) {
                            $errors[] = $errMsg;
                        }
                    }
                }
            }

            // No telepon format check
            if (!empty($noTelp) && !preg_match('/^[0-9+\-\s]{7,20}$/', $noTelp)) {
                $errors[] = 'Nomor Telepon format tidak valid';
            }

            // RT/RW length
            if (!empty($rt) && strlen($rt) > 3) $errors[] = 'RT maksimal 3 karakter';
            if (!empty($rw) && strlen($rw) > 3) $errors[] = 'RW maksimal 3 karakter';

            // Duplikat dalam file
            $nameKey = strtolower($nama);
            if (!empty($nama)) {
                if (in_array($nameKey, $seenInFile)) {
                    $errors[] = "Nama \"{$nama}\" muncul lebih dari satu kali dalam file ini";
                } else {
                    $seenInFile[] = $nameKey;
                }

                // Duplikat dengan database
                if (in_array($nameKey, $existingNames)) {
                    $errors[] = "Nama \"{$nama}\" kemungkinan sudah terdaftar di database";
                }
            }

            $rowData = [
                'row'              => $rowNum,
                'nama'             => $nama,
                'jenis_kelamin'    => $jenisKelamin,
                'tanggal_lahir_raw'=> $tanggalLahir,
                'tanggal_lahir'    => $parsedDate?->format('Y-m-d'),
                'nama_orang_tua'   => $namaOrangTua,
                'no_telepon_orang_tua' => $noTelp,
                'kelurahan'        => $kalurahanModel?->nama ?? $kelurahan,
                'dusun'            => $dusunModel?->nama ?? $dusun,
                'dusun_id'         => $dusunModel?->id,
                'nama_posyandu'    => $posyanduModel?->nama_posyandu ?? $namaPosyandu,
                'posyandu_id'      => $posyanduId,
                'rt'               => $rt ?: null,
                'rw'               => $rw ?: null,
            ];

            if (empty($errors)) {
                $valid[]   = $rowData;
            } else {
                $invalid[] = array_merge($rowData, ['errors' => $errors]);
            }
        }

        return response()->json([
            'success' => true,
            'message' => 'Validasi selesai.',
            'summary' => [
                'total'   => count($valid) + count($invalid),
                'valid'   => count($valid),
                'invalid' => count($invalid),
            ],
            'valid'   => $valid,
            'invalid' => $invalid,
        ]);
    }

    /**
     * POST /api/anak/import
     * Simpan data yang sudah divalidasi ke database.
     */
    public function import(Request $request)
    {
        if ($request->user()->role !== 'bidan') {
            return response()->json(['success' => false, 'message' => 'Hanya Bidan yang dapat mengimpor data.'], 403);
        }

        $request->validate([
            'rows'                          => ['required', 'array', 'min:1'],
            'rows.*.posyandu_id'            => ['required', 'exists:posyandus,id'],
            'rows.*.dusun_id'               => ['nullable', 'exists:dusuns,id'],
            'rows.*.nama'                   => ['required', 'string', 'max:255'],
            'rows.*.jenis_kelamin'          => ['required', 'in:Laki-laki,Perempuan'],
            'rows.*.tanggal_lahir'          => ['required', 'date'],
            'rows.*.nama_orang_tua'         => ['required', 'string', 'max:255'],
            'rows.*.no_telepon_orang_tua'   => ['nullable', 'string', 'max:20'],
            'rows.*.kelurahan'              => ['nullable', 'string', 'max:255'],
            'rows.*.dusun'                  => ['nullable', 'string', 'max:255'],
            'rows.*.rt'                     => ['nullable', 'string', 'max:3'],
            'rows.*.rw'                     => ['nullable', 'string', 'max:3'],
        ]);

        $rows    = $request->input('rows');
        $saved   = 0;
        $failed  = [];

        DB::transaction(function () use ($rows, &$saved, &$failed) {
            foreach ($rows as $idx => $row) {
                $rowNumber = $row['row'] ?? ($idx + 2);
                try {
                    $posyandu = Posyandu::find($row['posyandu_id']);
                    if (!empty($row['dusun_id'])) {
                        $dusun = Dusun::with(['kalurahan', 'posyandus'])->find($row['dusun_id']);
                        $check = WilayahValidator::validateAnakWilayah($dusun, $posyandu);
                    } else {
                        $resolved = WilayahValidator::resolveDusunFromText($row['kelurahan'] ?? null, $row['dusun'] ?? null);
                        $check = $resolved['ok']
                            ? WilayahValidator::validateAnakWilayah($resolved['dusun'], $posyandu)
                            : $resolved;
                    }

                    if (!$check['ok']) {
                        $errMsg = collect($check['errors'])->flatten()->implode(' ');
                        $failed[] = [
                            'row'   => $rowNumber,
                            'nama'  => $row['nama'] ?? '—',
                            'error' => $errMsg,
                        ];
                        continue;
                    }

                    Anak::create([
                        'posyandu_id'          => $posyandu->id,
                        'dusun_id'             => $check['dusun']->id,
                        'nama'                 => $row['nama'],
                        'jenis_kelamin'        => $row['jenis_kelamin'],
                        'tanggal_lahir'        => $row['tanggal_lahir'],
                        'nama_orang_tua'       => $row['nama_orang_tua'],
                        'no_telepon_orang_tua' => $row['no_telepon_orang_tua'] ?? null,
                        'kelurahan'            => $check['kalurahan']->nama,
                        'dusun'                => $check['dusun']->nama,
                        'rt'                   => $row['rt'] ?? null,
                        'rw'                   => $row['rw'] ?? null,
                    ]);
                    $saved++;
                } catch (\Exception $e) {
                    $failed[] = [
                        'row'   => $rowNumber,
                        'nama'  => $row['nama'] ?? '—',
                        'error' => $e->getMessage(),
                    ];
                }
            }
        });

        return response()->json([
            'success' => true,
            'message' => "Import selesai. {$saved} data berhasil disimpan." . (count($failed) ? ' ' . count($failed) . ' data gagal.' : ''),
            'saved'   => $saved,
            'failed'  => $failed,
        ]);
    }

    /*
    |--------------------------------------------------------------------------
    | Helpers
    |--------------------------------------------------------------------------
    */
    private function parseDate(string $value): ?Carbon
    {
        // Try DD/MM/YYYY
        try {
            return Carbon::createFromFormat('d/m/Y', $value)->startOfDay();
        } catch (\Exception) {}

        // Try YYYY-MM-DD (fallback)
        try {
            return Carbon::parse($value)->startOfDay();
        } catch (\Exception) {}

        // Try numeric Excel serial date
        if (is_numeric($value)) {
            try {
                return Carbon::instance(\PhpOffice\PhpSpreadsheet\Shared\Date::excelToDateTimeObject((float)$value));
            } catch (\Exception) {}
        }

        return null;
    }
}
