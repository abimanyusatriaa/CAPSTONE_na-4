<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('diagnoses', function (Blueprint $table) {
            $table->id();

            $table->foreignId('pemeriksaan_id')
                ->constrained('pemeriksaans')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->foreignId('bidan_id')
                ->constrained('users')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->enum('status', [
                'sehat',
                'sakit',
                'kurang_gizi',
                'perlu_penanganan',
                'kondisi_gawat',
            ]);

            $table->text('catatan')->nullable();

            $table->dateTime('tanggal_diagnosis');

            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('diagnoses');
    }
};