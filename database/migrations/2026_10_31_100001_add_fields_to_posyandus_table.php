<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        Schema::table('posyandus', function (Blueprint $table) {
            $table->string('no_telepon')->nullable()->after('alamat');
            $table->string('nama_pic')->nullable()->after('no_telepon');
            $table->string('dusun')->nullable()->after('nama_pic');
            $table->string('kelurahan')->nullable()->after('dusun');
            $table->string('kecamatan')->default('Gamping')->after('kelurahan');
        });
    }

    public function down(): void
    {
        Schema::table('posyandus', function (Blueprint $table) {
            $table->dropColumn([
                'no_telepon',
                'nama_pic',
                'dusun',
                'kelurahan',
                'kecamatan',
            ]);
        });
    }
};
