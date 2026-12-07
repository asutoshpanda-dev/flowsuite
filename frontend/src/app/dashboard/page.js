"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { api, clearTokens, getTokens } from "@/lib/api";

export default function DashboardPage() {
    const router = useRouter();
    const [me, setMe] = useState(null);
    const [workspaces, setWorkspaces] = useState([]);

    useEffect(() => {
        Promise.all([api("/api/me", { auth: true }), api("/api/workspaces", { auth: true })])
            .then(([user, spaces]) => {
                setMe(user);
                setWorkspaces(spaces);
            })
            .catch(() => {
                clearTokens();
                router.replace("/login");
            });
    }, [router]);

    async function handleLogout() {
        try {
            await api("/api/auth/logout", {
                method: "POST",
                body: { refreshToken: getTokens().refreshToken },
            });
        } catch {
            // Log out on this device even if the server call fails
        }
        clearTokens();
        router.push("/login");
    }

    if (!me) return <main className="p-6">Loading...</main>;

    return (
        <main className="mx-auto max-w-2xl p-6">
            <h1 className="text-2xl font-semibold">Welcome, {me.fullName}</h1>
            <p className="mt-2 text-gray-600">{me.email}</p>

            <h2 className="mt-8 text-lg font-semibold">Your workspaces</h2>
            <ul className="mt-2 flex flex-col gap-2">
                {workspaces.map((ws) => (
                    <li key={ws.workspaceId} className="flex items-center justify-between rounded border p-3">
            <span>
              {ws.name} <span className="text-sm text-gray-500">({ws.role})</span>
            </span>
                        <div className="flex gap-4">
                            <Link href={`/workspaces/${ws.workspaceId}/projects`} className="underline">
                                Projects
                            </Link>
                            <Link href={`/workspaces/${ws.workspaceId}/billing`} className="underline">
                                Plan
                            </Link>
                            <Link href={`/workspaces/${ws.workspaceId}/members`} className="underline">
                                Members
                            </Link>
                        </div>
                    </li>
                ))}
            </ul>

            <button onClick={handleLogout} className="mt-8 rounded border px-3 py-2">
                Log out
            </button>
        </main>
    );
}