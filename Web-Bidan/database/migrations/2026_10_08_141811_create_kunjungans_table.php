<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('kunjungans', function (Blueprint $table) {
            $table->id();

            $table->foreignId('posyandu_id')
                ->constrained('posyandus')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->foreignId('kader_id')
                ->constrained('users')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->date('tanggal_kunjungan');

            $table->time('waktu_mulai')->nullable();
            $table->time('waktu_selesai')->nullable();

            $table->string('lokasi')->nullable();

            $table->text('keterangan')->nullable();

            $table->enum('status', [
                'terjadwal',
                'berlangsung',
                'selesai',
                'dibatalkan',
            ])->default('terjadwal');

            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('kunjungans');
    }
};