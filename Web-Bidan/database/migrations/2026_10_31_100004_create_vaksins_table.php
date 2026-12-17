<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('vaksins', function (Blueprint $table) {
            $table->id();
            $table->string('nama');
            $table->enum('jenis', ['wajib', 'anjuran']);
            $table->unsignedSmallInteger('usia_ideal_bulan');
            $table->unsignedSmallInteger('usia_maks_bulan')->nullable();
            $table->text('keterangan')->nullable();
            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('vaksins');
    }
};
