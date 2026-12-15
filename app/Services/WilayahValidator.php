<?php

namespace App\Services;

use App\Models\Dusun;
use App\Models\Kalurahan;
use App\Models\Posyandu;

class WilayahValidator
{
    /**
     * Validasi kombinasi dusun dan posyandu berdasarkan aturan master wilayah.
     *
     * Mengembalikan array:
     *   ['ok' => true, 'kalurahan' => Kalurahan, 'dusun' => Dusun, 'posyandu' => Posyandu]
     * atau:
     *   ['ok' => false, 'errors' => ['field' => ['pesan berbahasa Indonesia']]]
     */
    public static function validateAnakWilayah(?Dusun $dusun, ?Posyandu $posyandu): array
    {
        if (!$dusun) {
            return [
                'ok' => false,
                'errors' => [
                    'dusun_id' => ['Dusun wajib dipilih dari daftar wilayah resmi.'],
                ],
            ];
        }

        if (!$posyandu) {
            return [
                'ok' => false,
                'errors' => [
                    'posyandu_id' => ['Posyandu wajib dipilih dari daftar wilayah resmi.'],
                ],
            ];
        }

        $dusun->loadMissing('kalurahan', 'posyandus');
        $kalurahan = $dusun->kalurahan;

        if (!$kalurahan) {
            return [
                'ok' => false,
                'errors' => [
                    'dusun_id' => ['Data kalurahan untuk dusun yang dipilih tidak valid.'],
                ],
            ];
        }

        if ($posyandu->kalurahan_id === null || (int) $posyandu->kalurahan_id !== (int) $kalurahan->id) {
            return [
                'ok' => false,
                'errors' => [
                    'posyandu_id' => ['Posyandu harus berada di kalurahan yang sama dengan dusun yang dipilih.'],
                ],
            ];
        }

        if ($kalurahan->mode_posyandu === 'terikat_dusun') {
            $terhubung = $dusun->posyandus->contains('id', $posyandu->id);
            if (!$terhubung) {
                return [
                    'ok' => false,
                    'errors' => [
                        'posyandu_id' => ['Posyandu tidak sesuai dengan dusun yang dipilih.'],
                    ],
                ];
            }
        }

        return [
            'ok' => true,
            'kalurahan' => $kalurahan,
            'dusun' => $dusun,
            'posyandu' => $posyandu,
        ];
    }

    /**
     * Mencocokkan teks kalurahan dan dusun (dari klien lama atau import Excel)
     * secara persis (case-insensitive, trimmed) ke master database.
     */
    public static function resolveDusunFromText(?string $kelurahanText, ?string $dusunText): array
    {
        $kelTrim = trim((string) $kelurahanText);
        $dsnTrim = trim((string) $dusunText);

        if ($dsnTrim === '') {
            return ['ok' => false, 'errors' => ['dusun' => ['Dusun wajib diisi.']]];
        }

        if ($kelTrim !== '') {
            $kalurahan = Kalurahan::whereRaw('LOWER(nama) = ?', [mb_strtolower($kelTrim)])->first();
            if (!$kalurahan) {
                return [
                    'ok' => false,
                    'errors' => ['kelurahan' => ["Kalurahan \"{$kelTrim}\" tidak ditemukan dalam daftar wilayah resmi."]],
                ];
            }

            $dusun = Dusun::where('kalurahan_id', $kalurahan->id)
                ->whereRaw('LOWER(nama) = ?', [mb_strtolower($dsnTrim)])
                ->first();

            if (!$dusun) {
                return [
                    'ok' => false,
                    'errors' => ['dusun' => ["Dusun \"{$dsnTrim}\" tidak terdaftar di Kalurahan {$kalurahan->nama}."]],
                ];
            }

            return ['ok' => true, 'kalurahan' => $kalurahan, 'dusun' => $dusun];
        }

        // Tanpa teks kelurahan: cari dusun yang unik
        $matches = Dusun::with('kalurahan')
            ->whereRaw('LOWER(nama) = ?', [mb_strtolower($dsnTrim)])
            ->get();

        if ($matches->isEmpty()) {
            return [
                'ok' => false,
                'errors' => ['dusun' => ["Dusun \"{$dsnTrim}\" tidak ditemukan dalam daftar wilayah resmi."]],
            ];
        }

        if ($matches->count() > 1) {
            return [
                'ok' => false,
                'errors' => ['dusun' => ["Dusun \"{$dsnTrim}\" ditemukan di lebih dari satu kalurahan. Mohon sertakan kalurahan."]],
            ];
        }

        $dusun = $matches->first();
        return ['ok' => true, 'kalurahan' => $dusun->kalurahan, 'dusun' => $dusun];
    }
}
