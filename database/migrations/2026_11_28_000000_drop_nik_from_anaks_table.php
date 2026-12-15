<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Database\Schema\Blueprint;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        if (Schema::hasTable('anaks') && Schema::hasColumn('anaks', 'nik')) {
            Schema::table('anaks', function (Blueprint $table) {
                $table->dropColumn('nik');
            });
        }
    }

    public function down(): void
    {
        if (Schema::hasTable('anaks') && !Schema::hasColumn('anaks', 'nik')) {
            Schema::table('anaks', function (Blueprint $table) {
                $table->string('nik', 16)->unique()->nullable()->after('posyandu_id');
            });
        }
    }
};
