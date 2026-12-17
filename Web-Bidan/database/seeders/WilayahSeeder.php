<?php

namespace Database\Seeders;

use App\Models\Dusun;
use App\Models\Kalurahan;
use App\Models\Posyandu;
use Illuminate\Database\Seeder;
use Illuminate\Support\Facades\DB;

class WilayahSeeder extends Seeder
{
    /**
     * Seed data master wilayah asli Puskesmas Gamping 1 secara idempoten.
     * Sumber data: database/data/wilayah.php
     */
    public function run(): void
    {
        $wilayahData = require database_path('data/wilayah.php');

        DB::transaction(function () use ($wilayahData) {
            foreach ($wilayahData as $kalDef) {
                $kalurahan = Kalurahan::updateOrCreate(
                    ['nama' => $kalDef['nama']],
                    ['mode_posyandu' => $kalDef['mode_posyandu']]
                );

                if ($kalDef['mode_posyandu'] === 'bebas') {
                    // Seed dusuns
                    $dusunMap = [];
                    foreach ($kalDef['dusuns'] as $dusunNama) {
                        $dusun = Dusun::updateOrCreate(
                            [
                                'kalurahan_id' => $kalurahan->id,
                                'nama' => $dusunNama,
                            ],
                            []
                        );
                        $dusunMap[mb_strtolower($dusunNama)] = $dusun;
                    }

                    // Seed posyandus & optional informational pivot
                    foreach ($kalDef['posyandus'] as $posDef) {
                        $ket = $posDef['keterangan_wilayah'] ?? null;
                        $matchedDusun = $ket ? ($dusunMap[mb_strtolower($ket)] ?? null) : null;

                        $posyandu = Posyandu::updateOrCreate(
                            [
                                'kalurahan_id' => $kalurahan->id,
                                'nama_posyandu' => $posDef['nama'],
                            ],
                            [
                                'keterangan_wilayah' => $ket,
                                'kelurahan' => $kalurahan->nama,
                                'dusun' => $matchedDusun?->nama,
                                'kecamatan' => 'Gamping',
                                'latitude' => null,
                                'longitude' => null,
                            ]
                        );

                        // Pivot hanya sebagai informasi jika keterangan berupa nama dusun
                        if ($matchedDusun) {
                            $posyandu->dusuns()->syncWithoutDetaching([$matchedDusun->id]);
                        }
                    }
                } else {
                    // mode_posyandu === 'terikat_dusun' (Balecatur)
                    $posyanduDusuns = [];

                    foreach ($kalDef['pasangan'] as $pair) {
                        $dusun = Dusun::updateOrCreate(
                            [
                                'kalurahan_id' => $kalurahan->id,
                                'nama' => $pair['dusun'],
                            ],
                            []
                        );

                        $posyandu = Posyandu::updateOrCreate(
                            [
                                'kalurahan_id' => $kalurahan->id,
                                'nama_posyandu' => $pair['posyandu'],
                            ],
                            [
                                'kelurahan' => $kalurahan->nama,
                                'kecamatan' => 'Gamping',
                                'latitude' => null,
                                'longitude' => null,
                            ]
                        );

                        $posyandu->dusuns()->syncWithoutDetaching([$dusun->id]);

                        $posyanduDusuns[$posyandu->id][] = $dusun->nama;
                    }

                    // Perbarui kolom teks keterangan_wilayah & dusun untuk konsistensi tampilan lama
                    foreach ($posyanduDusuns as $posyanduId => $dusunNames) {
                        $joined = implode(', ', $dusunNames);
                        Posyandu::where('id', $posyanduId)->update([
                            'keterangan_wilayah' => $joined,
                            'dusun' => $joined,
                        ]);
                    }
                }
            }
        });

        $this->command?->info(
            '✓ WilayahSeeder selesai: '
            . Kalurahan::count() . ' kalurahan, '
            . Dusun::count() . ' dusun, '
            . Posyandu::whereNotNull('kalurahan_id')->count() . ' posyandu, '
            . DB::table('dusun_posyandu')->count() . ' relasi dusun_posyandu.'
        );
    }
}
