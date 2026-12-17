<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\User;
use Illuminate\Http\Request;
use Illuminate\Support\Facades\Hash;

class BidanController extends Controller
{
    /**
     * Menampilkan daftar akun Bidan (khusus Admin).
     */
    public function index(Request $request)
    {
        $query = User::where('role', 'bidan')->latest();

        if ($request->filled('search')) {
            $s = $request->search;
            $query->where(function ($q) use ($s) {
                $q->where('name', 'like', "%{$s}%")
                    ->orWhere('email', 'like', "%{$s}%")
                    ->orWhere('nik', 'like', "%{$s}%");
            });
        }

        return response()->json([
            'success' => true,
            'message' => 'Daftar akun Bidan berhasil diambil.',
            'data' => $query->get(),
        ]);
    }

    /**
     * Membuat akun Bidan baru (khusus Admin).
     */
    public function store(Request $request)
    {
        $data = $request->validate([
            'name' => ['required', 'string', 'max:255'],
            'email' => ['required', 'email', 'max:255', 'unique:users,email'],
            'nik' => ['nullable', 'digits:16', 'unique:users,nik'],
            'no_telepon' => ['nullable', 'string', 'max:20'],
            'alamat' => ['nullable', 'string'],
            'password' => ['required', 'string', 'min:8'],
        ], [
            'name.required' => 'Nama Bidan wajib diisi.',
            'email.required' => 'Alamat email wajib diisi.',
            'email.unique' => 'Email sudah terdaftar.',
            'nik.digits' => 'NIK harus berupa 16 digit angka.',
            'nik.unique' => 'NIK sudah terdaftar.',
            'password.required' => 'Kata sandi wajib diisi.',
            'password.min' => 'Kata sandi minimal 8 karakter.',
        ]);

        $data['role'] = 'bidan';
        $data['status_aktif'] = 'aktif';
        $data['password'] = Hash::make($data['password']);

        $bidan = User::create($data);

        return response()->json([
            'success' => true,
            'message' => 'Akun Bidan berhasil ditambahkan.',
            'data' => $bidan,
        ], 201);
    }

    /**
     * Menampilkan detail akun Bidan.
     */
    public function show(User $bidan)
    {
        if ($bidan->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'User yang diminta bukan Bidan.',
            ], 404);
        }

        return response()->json([
            'success' => true,
            'message' => 'Detail akun Bidan berhasil diambil.',
            'data' => $bidan,
        ]);
    }

    /**
     * Memperbarui akun Bidan (khusus Admin).
     */
    public function update(Request $request, User $bidan)
    {
        if ($bidan->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'User yang diminta bukan Bidan.',
            ], 404);
        }

        $data = $request->validate([
            'name' => ['required', 'string', 'max:255'],
            'email' => ['required', 'email', 'max:255', 'unique:users,email,' . $bidan->id],
            'nik' => ['nullable', 'digits:16', 'unique:users,nik,' . $bidan->id],
            'no_telepon' => ['nullable', 'string', 'max:20'],
            'alamat' => ['nullable', 'string'],
            'password' => ['nullable', 'string', 'min:8'],
        ]);

        if (!empty($data['password'])) {
            $data['password'] = Hash::make($data['password']);
        } else {
            unset($data['password']);
        }

        $bidan->update($data);

        return response()->json([
            'success' => true,
            'message' => 'Akun Bidan berhasil diperbarui.',
            'data' => $bidan,
        ]);
    }

    /**
     * Menghapus akun Bidan (khusus Admin).
     */
    public function destroy(User $bidan)
    {
        if ($bidan->role !== 'bidan') {
            return response()->json([
                'success' => false,
                'message' => 'User yang diminta bukan Bidan.',
            ], 404);
        }

        if ($bidan->validasi()->exists() || $bidan->kunjunganBidan()->exists()) {
            return response()->json([
                'success' => false,
                'message' => 'Akun Bidan tidak dapat dihapus karena memiliki riwayat validasi atau penjadwalan.',
            ], 422);
        }

        $bidan->delete();

        return response()->json([
            'success' => true,
            'message' => 'Akun Bidan berhasil dihapus.',
        ]);
    }
}
