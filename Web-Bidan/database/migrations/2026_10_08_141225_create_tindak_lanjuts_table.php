<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('tindak_lanjuts', function (Blueprint $table) {
            $table->id();

            $table->foreignId('pemeriksaan_id')
                ->constrained('pemeriksaans')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->foreignId('bidan_id')
                ->constrained('users')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->enum('jenis_tindak_lanjut', [
                'pemantauan',
                'kunjungan_ulang',
                'rujukan',
                'edukasi',
            ]);

            $table->text('keterangan')->nullable();

            $table->date('tanggal_rencana')->nullable();

            $table->enum('status', [
                'direncanakan',
                'berjalan',
                'selesai',
                'dibatalkan',
            ])->default('direncanakan');

            $table->date('tanggal_selesai')->nullable();

            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('tindak_lanjuts');
    }
};