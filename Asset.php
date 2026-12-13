<?php

namespace App\Http\Controllers\Api;

use App\Http\Controllers\Controller;
use App\Models\Category; // yookaan App\Category haala version Laravel keetii irratti
use Illuminate\Http\Request;

class CategoryController extends Controller
{
    public function index(Request $request)
    {
        $query = Category::query();

        if ($request->filled('type')) {
            $query->where('type_id', $request->input('type'));
        }

        return response()->json($query->get());
    }
}
