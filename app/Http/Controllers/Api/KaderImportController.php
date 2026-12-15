<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Posyandu;
use App\Models\User;
use Carbon\Carbon;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Hash;
use PhpOffice\PhpSpreadsheet\Cell\DataValidation;
use PhpOffice\PhpSpreadsheet\IOFactory;
use PhpOffice\PhpSpreadsheet\Spreadsheet;
use PhpOffice\PhpSpreadsheet\Style\Alignment;
use PhpOffice\PhpSpreadsheet\Style\Border;
use PhpOffice\PhpSpreadsheet\Style\Fill;
use PhpOffice\PhpSpreadsheet\Writer\Xlsx;

class KaderImportController extends Controller
{
    /*
    |--------------------------------------------------------------------------
    | Kolom template Excel (urutan harus konsisten)
    |--------------------------------------------------------------------------
    */
    private const COLUMNS = [
        'A' => 'Nama Lengkap Kader',
        'B' => 'NIK (16 Digit)',
        'C' => 'Alamat Email',
        'D' => 'Nomor Telepon / WhatsApp',
        'E' => 'Nama Posyandu',
        'F' => 'Wilayah Kerja',
        'G' => 'Tanggal Bergabung',
        'H' => 'Status Keaktifan',
        'I' => 'Alamat Domisili',
        'J' => 'Kata Sandi',
    ];

    /**
     * GET /api/kader/template
     * Download template Excel kosong untuk data kader.
     */
    public function downloadTemplate(Request $request)
    {
        if (!in_array($request->user()->role, ['bidan', 'admin'])) {
            abort(403, 'Hanya Bidan dan Admin yang dapat mengakses fitur ini.');
        }

        $spreadsheet = new Spreadsheet();
        $spreadsheet->getProperties()
            ->setTitle('Template Import Data Kader')
            ->setCreator('SiPosyandu Gamping');

        // ── Sheet 1: Data Kader ──────────────────────────────────
        $sheet = $spreadsheet->getActiveSheet();
        $sheet->setTitle('Data Kader');

        // Header style
        $headerStyle = [
            'font'      => ['bold' => true, 'color' => ['rgb' => 'FFFFFF'], 'size' => 11],
            'fill'      => ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => '059669']],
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
        $sheet->getRowDimension(1)->setRowHeight(24);

        // Example row (row 2) — marked as contoh
        $example = [
            'A' => 'Siti Nurhaliza',
            'B' => '3404015508920005',
            'C' => 'siti.nurhaliza@posyandu.id',
            'D' => '081234567890',
            'E' => 'Posyandu Melati Ambarketawang',
            'F' => 'Gamping Lor',
            'G' => '01/01/2024',
            'H' => 'Aktif',
            'I' => 'RT 02 / RW 05, Gamping Lor, Ambarketawang',
            'J' => 'password123',
        ];
        foreach ($example as $col => $val) {
            $sheet->setCellValue($col . '2', $val);
        }

        // Mark example row with light yellow background
        $sheet->getStyle('A2:J2')->applyFromArray([
            'fill' => ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => 'FFFBEB']],
        ]);

        // Format NIK, No Telepon, Tanggal, Password as text so leading zeros & formats are preserved
        foreach (['B', 'D', 'G', 'J'] as $col) {
            $sheet->getStyle($col . '2:' . $col . '1000')->getNumberFormat()->setFormatCode('@');
        }

        // Data validation: Status Keaktifan dropdown
        $validation = new DataValidation();
        $validation->setType(DataValidation::TYPE_LIST)
            ->setErrorStyle(DataValidation::STYLE_INFORMATION)
            ->setAllowBlank(false)
            ->setShowInputMessage(true)
            ->setShowErrorMessage(true)
            ->setShowDropDown(true)
            ->setFormula1('"Aktif,Tidak Aktif"')
            ->setPromptTitle('Status Keaktifan')
            ->setPrompt('Pilih Aktif atau Tidak Aktif.')
            ->setErrorTitle('Input tidak valid')
            ->setError('Hanya boleh Aktif atau Tidak Aktif.');
        for ($i = 2; $i <= 1000; $i++) {
            $sheet->getCell("H{$i}")->setDataValidation(clone $validation);
        }

        // Note below headers
        $sheet->setCellValue('A1002', '⚠ CATATAN: Baris ke-2 (warna kuning) adalah contoh, silakan hapus sebelum import. NIK wajib 16 digit. Format Tanggal Bergabung: DD/MM/YYYY. Kata Sandi bersifat opsional (jika kosong akan otomatis diisi: password123).');
        $sheet->getStyle('A1002')->applyFromArray([
            'font' => ['italic' => true, 'color' => ['rgb' => '92400E'], 'size' => 10],
            'fill' => ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => 'FEF3C7']],
        ]);
        $sheet->mergeCells('A1002:J1002');

        // ── Sheet 2: Petunjuk ────────────────────────────────────
        $guideSheet = $spreadsheet->createSheet();
        $guideSheet->setTitle('Petunjuk');

        $guides = [
            [1, 'PETUNJUK PENGISIAN TEMPLATE IMPORT DATA KADER POSYANDU', true, '059669'],
            [2, '', false, null],
            [3, 'KOLOM WAJIB DIISI:', true, null],
            [4, '• Nama Lengkap Kader: Nama lengkap kader posyandu.', false, null],
            [5, '• NIK (16 Digit): Nomor Induk Kependudukan (tepat 16 digit angka, tidak boleh duplikat).', false, null],
            [6, '• Alamat Email: Email aktif kader yang unik (digunakan untuk login akun).', false, null],
            [7, '• Nomor Telepon / WhatsApp: Nomor kontak aktif kader.', false, null],
            [8, '• Nama Posyandu: Nama posyandu tempat kader bertugas (harus sesuai daftar terdaftar).', false, null],
            [9, '• Wilayah Kerja: Nama dusun atau cakupan wilayah tugas kader.', false, null],
            [10, '• Tanggal Bergabung: Tanggal mulai aktif bertugas (format: DD/MM/YYYY, contoh: 01/01/2024).', false, null],
            [11, '• Status Keaktifan: Pilih "Aktif" atau "Tidak Aktif".', false, null],
            [12, '', false, null],
            [13, 'KOLOM OPSIONAL:', true, null],
            [14, '• Alamat Domisili: Alamat tempat tinggal kader.', false, null],
            [15, '• Kata Sandi: Password login (minimal 8 karakter). Jika dikosongkan, default: password123.', false, null],
            [16, '', false, null],
            [17, 'CATATAN PENTING:', true, null],
            [18, '• Hapus baris contoh (baris ke-2 berwarna kuning) sebelum mengupload file.', false, null],
            [19, '• Format tanggal HARUS DD/MM/YYYY. Contoh salah: 2024-01-01, 1/1/2024.', false, null],
            [20, '• Nama Posyandu harus sesuai dengan nama yang terdaftar di sistem (peka huruf besar-kecil diabaikan).', false, null],
            [21, '• Jangan mengubah nama atau urutan kolom di Sheet "Data Kader".', false, null],
            [22, '• Simpan file dalam format .xlsx sebelum diupload.', false, null],
        ];

        $guideSheet->getColumnDimension('A')->setWidth(90);
        foreach ($guides as [$row, $text, $bold, $bgColor]) {
            $guideSheet->setCellValue("A{$row}", $text);
            $style = ['font' => ['bold' => $bold]];
            if ($bgColor) {
                $style['fill'] = ['fillType' => Fill::FILL_SOLID, 'startColor' => ['rgb' => $bgColor]];
                $style['font']['color'] = ['rgb' => 'FFFFFF'];
            }
            $guideSheet->getStyle("A{$row}")->applyFromArray($style);
        }

        // Set active sheet to Data Kader
        $spreadsheet->setActiveSheetIndex(0);

        // Output
        $writer = new Xlsx($spreadsheet);
        ob_start();
        $writer->save('php://output');
        $content = ob_get_clean();

        return response($content, 200, [
            'Content-Type'        => 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
            'Content-Disposition' => 'attachment; filename="Template_Import_Data_Kader_Posyandu.xlsx"',
            'Cache-Control'       => 'max-age=0',
        ]);
    }

    /**
     * POST /api/kader/validate-import
     * Validasi file Excel kader, kembalikan preview + daftar error (tidak simpan).
     */
    public function validateImport(Request $request)
    {
        if (!in_array($request->user()->role, ['bidan', 'admin'])) {
            return response()->json(['success' => false, 'message' => 'Hanya Bidan dan Admin yang dapat mengimpor data.'], 403);
        }

        $request->validate([
            'file' => ['required', 'file', 'mimes:xlsx,xls', 'max:5120'],
        ]);

        try {
            $spreadsheet = IOFactory::load($request->file('file')->getPathname());
        } catch (\Exception $e) {
            return response()->json(['success' => false, 'message' => 'File Excel tidak dapat dibaca atau rusak.'], 422);
        }

        $sheet = $spreadsheet->getSheetByName('Data Kader') ?? $spreadsheet->getActiveSheet();
        $rows  = $sheet->toArray(null, true, true, true);

        // Check header row
        $expectedHeaders = array_values(self::COLUMNS);
        $actualHeaders   = array_values(array_filter(
            array_map(fn($col) => trim((string)($rows[1][$col] ?? '')), array_keys(self::COLUMNS))
        ));

        if ($actualHeaders !== $expectedHeaders) {
            return response()->json([
                'success' => false,
                'message' => 'Nama atau urutan kolom tidak sesuai template. Pastikan menggunakan template resmi import kader.',
            ], 422);
        }

        // Load posyandu list for name → id mapping
        $posyandus = Posyandu::all()->keyBy(fn($p) => strtolower(trim($p->nama_posyandu)));

        // Load existing NIKs and emails for duplicate detection
        $existingNiks = User::whereNotNull('nik')->pluck('nik')->map(fn($n) => trim((string)$n))->toArray();
        $existingEmails = User::pluck('email')->map(fn($e) => strtolower(trim((string)$e)))->toArray();

        $valid   = [];
        $invalid = [];
        $seenNiksInFile = [];
        $seenEmailsInFile = [];

        $lastRow = $sheet->getHighestRow();

        for ($rowNum = 2; $rowNum <= $lastRow; $rowNum++) {
            $row = $rows[$rowNum] ?? [];

            $get = fn($col) => trim((string)($row[$col] ?? ''));

            $name             = $get('A');
            $nik              = $get('B');
            $email            = $get('C');
            $noTelepon        = $get('D');
            $namaPosyandu     = $get('E');
            $wilayahKerja     = $get('F');
            $tanggalBergabung = $get('G');
            $statusAktifRaw   = $get('H');
            $alamat           = $get('I');
            $password         = $get('J');

            // Skip totally empty rows
            $allValues = array_filter(array_values($row), fn($v) => trim((string)$v) !== '');
            if (empty($allValues)) continue;

            $errors = [];

            // 1. Wajib: Nama Lengkap
            if (empty($name)) {
                $errors[] = 'Nama Lengkap Kader wajib diisi';
            }

            // 2. Wajib: NIK (16 digit angka, unik)
            if (empty($nik)) {
                $errors[] = 'NIK wajib diisi';
            } elseif (!preg_match('/^[0-9]{16}$/', $nik)) {
                $errors[] = 'NIK harus berupa 16 digit angka';
            } else {
                if (in_array($nik, $seenNiksInFile)) {
                    $errors[] = "NIK \"{$nik}\" muncul lebih dari satu kali dalam file ini";
                } else {
                    $seenNiksInFile[] = $nik;
                }

                if (in_array($nik, $existingNiks)) {
                    $errors[] = "NIK \"{$nik}\" sudah terdaftar di database";
                }
            }

            // 3. Wajib: Alamat Email (format email, unik)
            if (empty($email)) {
                $errors[] = 'Alamat Email wajib diisi';
            } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
                $errors[] = 'Format Alamat Email tidak valid';
            } else {
                $emailLower = strtolower($email);
                if (in_array($emailLower, $seenEmailsInFile)) {
                    $errors[] = "Alamat Email \"{$email}\" muncul lebih dari satu kali dalam file ini";
                } else {
                    $seenEmailsInFile[] = $emailLower;
                }

                if (in_array($emailLower, $existingEmails)) {
                    $errors[] = "Alamat Email \"{$email}\" sudah terdaftar di database";
                }
            }

            // 4. Wajib: Nomor Telepon
            if (empty($noTelepon)) {
                $errors[] = 'Nomor Telepon wajib diisi';
            } elseif (!preg_match('/^[0-9+\-\s]{7,20}$/', $noTelepon)) {
                $errors[] = 'Format Nomor Telepon tidak valid';
            }

            // 5. Wajib: Unit Posyandu
            $posyanduId = null;
            $posyanduDusun = null;
            if (empty($namaPosyandu)) {
                $errors[] = 'Nama Posyandu wajib diisi';
            } else {
                $posyandu = $posyandus->get(strtolower(trim($namaPosyandu)));
                if (!$posyandu) {
                    $errors[] = "Posyandu \"{$namaPosyandu}\" tidak ditemukan dalam daftar posyandu terdaftar";
                } else {
                    $posyanduId = $posyandu->id;
                    $posyanduDusun = $posyandu->dusun;
                }
            }

            // 6. Wajib: Wilayah Kerja (jika kosong, gunakan dusun posyandu)
            if (empty($wilayahKerja)) {
                if ($posyanduDusun) {
                    $wilayahKerja = $posyanduDusun;
                } else {
                    $errors[] = 'Wilayah Kerja wajib diisi';
                }
            }

            // 7. Wajib: Tanggal Bergabung
            $parsedDate = null;
            if (empty($tanggalBergabung)) {
                $errors[] = 'Tanggal Bergabung wajib diisi';
            } else {
                $parsedDate = $this->parseDate($tanggalBergabung);
                if ($parsedDate === null) {
                    $errors[] = 'Format Tanggal Bergabung tidak valid (gunakan DD/MM/YYYY, contoh: 01/01/2024)';
                } elseif ($parsedDate > now()) {
                    $errors[] = 'Tanggal Bergabung tidak boleh di masa depan';
                }
            }

            // 8. Wajib: Status Keaktifan ('aktif' / 'tidak_aktif')
            $statusAktif = 'aktif';
            if (empty($statusAktifRaw)) {
                $statusAktif = 'aktif';
            } else {
                $cleanStatus = strtolower(str_replace([' ', '-'], '_', $statusAktifRaw));
                if (in_array($cleanStatus, ['aktif', 'active'])) {
                    $statusAktif = 'aktif';
                } elseif (in_array($cleanStatus, ['tidak_aktif', 'nonaktif', 'non_aktif', 'inactive'])) {
                    $statusAktif = 'tidak_aktif';
                } else {
                    $errors[] = 'Status Keaktifan harus "Aktif" atau "Tidak Aktif"';
                }
            }

            // 9. Opsional: Kata Sandi (min 8 jika diisi)
            $cleanPassword = !empty($password) ? $password : 'password123';
            if (!empty($password) && strlen($password) < 8) {
                $errors[] = 'Kata Sandi minimal 8 karakter';
            }

            $rowData = [
                'row'                   => $rowNum,
                'name'                  => $name,
                'nik'                   => $nik,
                'email'                 => $email,
                'no_telepon'            => $noTelepon,
                'nama_posyandu'         => $namaPosyandu,
                'posyandu_id'           => $posyanduId,
                'wilayah_kerja'         => $wilayahKerja,
                'tanggal_bergabung_raw' => $tanggalBergabung,
                'tanggal_bergabung'     => $parsedDate?->format('Y-m-d'),
                'status_aktif'          => $statusAktif,
                'status_aktif_label'    => $statusAktif === 'aktif' ? 'Aktif' : 'Tidak Aktif',
                'alamat'                => $alamat ?: null,
                'password'              => $cleanPassword,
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
     * POST /api/kader/import
     * Simpan data kader yang sudah divalidasi ke tabel users.
     */
    public function import(Request $request)
    {
        if (!in_array($request->user()->role, ['bidan', 'admin'])) {
            return response()->json(['success' => false, 'message' => 'Hanya Bidan dan Admin yang dapat mengimpor data.'], 403);
        }

        $request->validate([
            'rows'                     => ['required', 'array', 'min:1'],
            'rows.*.name'              => ['required', 'string', 'max:255'],
            'rows.*.nik'               => ['required', 'digits:16'],
            'rows.*.email'             => ['required', 'email', 'max:255'],
            'rows.*.no_telepon'        => ['required', 'string', 'max:20'],
            'rows.*.posyandu_id'       => ['required', 'exists:posyandus,id'],
            'rows.*.wilayah_kerja'     => ['required', 'string', 'max:255'],
            'rows.*.tanggal_bergabung' => ['required', 'date'],
            'rows.*.status_aktif'      => ['required', 'in:aktif,tidak_aktif'],
            'rows.*.alamat'            => ['nullable', 'string'],
            'rows.*.password'          => ['nullable', 'string', 'min:8'],
        ]);

        $rows    = $request->input('rows');
        $saved   = 0;
        $failed  = [];

        DB::transaction(function () use ($rows, &$saved, &$failed) {
            foreach ($rows as $idx => $row) {
                try {
                    // Check duplicate safeguard inside transaction
                    if (User::where('nik', $row['nik'])->exists()) {
                        throw new \Exception("NIK {$row['nik']} sudah terdaftar.");
                    }
                    if (User::where('email', $row['email'])->exists()) {
                        throw new \Exception("Email {$row['email']} sudah terdaftar.");
                    }

                    $plainPassword = !empty($row['password']) ? $row['password'] : 'password123';

                    User::create([
                        'name'              => $row['name'],
                        'email'             => $row['email'],
                        'password'          => Hash::make($plainPassword),
                        'role'              => 'kader',
                        'posyandu_id'       => $row['posyandu_id'],
                        'nik'               => $row['nik'],
                        'no_telepon'        => $row['no_telepon'],
                        'alamat'            => $row['alamat'] ?? null,
                        'status_aktif'      => $row['status_aktif'],
                        'wilayah_kerja'     => $row['wilayah_kerja'],
                        'tanggal_bergabung' => $row['tanggal_bergabung'],
                    ]);
                    $saved++;
                } catch (\Exception $e) {
                    $failed[] = [
                        'row'   => $row['row'] ?? ($idx + 2),
                        'name'  => $row['name'] ?? '—',
                        'error' => $e->getMessage(),
                    ];
                }
            }
        });

        return response()->json([
            'success' => true,
            'message' => "Import selesai. {$saved} data kader berhasil disimpan." . (count($failed) ? ' ' . count($failed) . ' data gagal.' : ''),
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

        // Try YYYY-MM-DD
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
