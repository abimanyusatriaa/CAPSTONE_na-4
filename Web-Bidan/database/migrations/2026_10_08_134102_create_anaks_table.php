<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    /**
     * Run the migrations.
     */
    public function up(): void
    {
        Schema::create('anaks', function (Blueprint $table) {
            $table->id();

            $table->foreignId('posyandu_id')
                ->constrained('posyandus')
                ->cascadeOnUpdate()
                ->restrictOnDelete();

            $table->string('nama');
            $table->enum('jenis_kelamin', [
                'Laki-laki',
                'Perempuan'
            ]);

            $table->date('tanggal_lahir');

            $table->string('nama_orang_tua');
            $table->string('no_telepon_orang_tua')->nullable();

            $table->string('kelurahan');
            $table->string('dusun');
            $table->string('rt', 3)->nullable();
            $table->string('rw', 3)->nullable();

            $table->string('foto')->nullable();

            $table->timestamps();
            $table->softDeletes();
        });
    }

    /**
     * Reverse the migrations.
     */
    public function down(): void
    {
        Schema::dropIfExists('anaks');
    }
};
