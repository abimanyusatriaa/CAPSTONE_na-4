<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('hasil_checklists', function (Blueprint $table) {
            $table->id();

            $table->foreignId('pemeriksaan_id')
                ->constrained('pemeriksaans')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->string('kategori');
            $table->string('pertanyaan');

            $table->enum('hasil', [
                'ya',
                'tidak',
            ]);

            $table->text('catatan')->nullable();

            $table->timestamps();
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('hasil_checklists');
    }
};