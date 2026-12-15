<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::create('imunisasis', function (Blueprint $table) {
            $table->id();

            $table->foreignId('anak_id')
                ->constrained('anaks')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->foreignId('vaksin_id')
                ->constrained('vaksins')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->foreignId('kader_id')
                ->nullable()
                ->constrained('users')
                ->cascadeOnUpdate()
                ->nullOnDelete();

            $table->date('tanggal_pemberian')->nullable();

            $table->enum('status', [
                'sudah',
                'belum',
                'ditunda',
            ])->default('belum');

            $table->text('alasan')->nullable();

            $table->timestamps();

            $table->unique(['anak_id', 'vaksin_id']);
        });
    }

    public function down(): void
    {
        Schema::dropIfExists('imunisasis');
    }
};
