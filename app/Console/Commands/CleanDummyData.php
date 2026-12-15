<?php

namespace App\Console\Commands;

use Illuminate\Console\Command;
use Illuminate\Support\Facades\DB;

class CleanDummyData extends Command
{
    protected $signature = 'dummy:clean
                            {--force : Skip confirmation prompt}';

    protected $description = 'Hapus semua data dummy (email @dummy.test, keterangan [DUMMY]). Vaksins master data dipertahankan.';

    public function handle(): int
    {
        if (!$this->option('force') && !$this->confirm('Yakin ingin menghapus semua data dummy? Aksi ini tidak dapat dibatalkan.')) {
            $this->info('Dibatalkan.');
            return self::SUCCESS;
        }

        $this->info('Menghapus data dummy...');

        // Collect dummy user IDs
        $dummyUserIds = DB::table('users')
            ->where('email', 'like', '%@dummy.test')
            ->pluck('id')
            ->toArray();

        // Collect dummy posyandu IDs (those created by seeder — matched by nama_pic filled + kecamatan Gamping)
        $dummyPosyanduIds = DB::table('posyandus')
            ->whereNotNull('nama_pic')
            ->where('kecamatan', 'Gamping')
            ->pluck('id')
            ->toArray();

        // Collect dummy anak IDs (belonging to dummy posyandus)
        $dummyAnakIds = DB::table('anaks')
            ->whereIn('posyandu_id', $dummyPosyanduIds)
            ->pluck('id')
            ->toArray();

        // Collect dummy pemeriksaan IDs
        $dummyPemeriksaanIds = DB::table('pemeriksaans')
            ->whereIn('anak_id', $dummyAnakIds)
            ->pluck('id')
            ->toArray();

        // Collect dummy kunjungan IDs
        $dummyKunjunganIds = DB::table('kunjungans')
            ->where('keterangan', 'like', '[DUMMY]%')
            ->pluck('id')
            ->toArray();

        DB::beginTransaction();

        try {
            // 1. imunisasis
            $delImunisasi = DB::table('imunisasis')
                ->whereIn('anak_id', $dummyAnakIds)
                ->delete();
            $this->line("  ✓ imunisasis: {$delImunisasi} baris dihapus");

            // 2. tindak_lanjuts
            $delTindak = DB::table('tindak_lanjuts')
                ->whereIn('pemeriksaan_id', $dummyPemeriksaanIds)
                ->delete();
            $this->line("  ✓ tindak_lanjuts: {$delTindak} baris dihapus");

            // 3. diagnoses
            $delDiagnosis = DB::table('diagnoses')
                ->whereIn('pemeriksaan_id', $dummyPemeriksaanIds)
                ->delete();
            $this->line("  ✓ diagnoses: {$delDiagnosis} baris dihapus");

            // 4. validasis
            $delValidasi = DB::table('validasis')
                ->whereIn('pemeriksaan_id', $dummyPemeriksaanIds)
                ->delete();
            $this->line("  ✓ validasis: {$delValidasi} baris dihapus");

            // 5. hasil_checklists
            $delChecklist = DB::table('hasil_checklists')
                ->whereIn('pemeriksaan_id', $dummyPemeriksaanIds)
                ->delete();
            $this->line("  ✓ hasil_checklists: {$delChecklist} baris dihapus");

            // 6. pemeriksaans
            $delPemeriksaan = DB::table('pemeriksaans')
                ->whereIn('id', $dummyPemeriksaanIds)
                ->delete();
            $this->line("  ✓ pemeriksaans: {$delPemeriksaan} baris dihapus");

            // 7. kunjungans
            $delKunjungan = DB::table('kunjungans')
                ->whereIn('id', $dummyKunjunganIds)
                ->delete();
            $this->line("  ✓ kunjungans: {$delKunjungan} baris dihapus");

            // 8. anaks (force delete, including soft-deleted)
            $delAnak = DB::table('anaks')
                ->whereIn('id', $dummyAnakIds)
                ->delete();
            $this->line("  ✓ anaks: {$delAnak} baris dihapus (force)");

            // 9. users @dummy.test
            $delUser = DB::table('users')
                ->whereIn('id', $dummyUserIds)
                ->delete();
            $this->line("  ✓ users: {$delUser} baris dihapus");

            // 10. posyandus dummy
            $delPosyandu = DB::table('posyandus')
                ->whereIn('id', $dummyPosyanduIds)
                ->delete();
            $this->line("  ✓ posyandus: {$delPosyandu} baris dihapus");

            // Vaksins dipertahankan
            $this->line("  ℹ vaksins: dipertahankan (master data)");

            DB::commit();

            $this->newLine();
            $this->info('🧹 Semua data dummy berhasil dihapus!');

            return self::SUCCESS;
        } catch (\Exception $e) {
            DB::rollBack();
            $this->error('Gagal menghapus data dummy: ' . $e->getMessage());
            return self::FAILURE;
        }
    }
}
