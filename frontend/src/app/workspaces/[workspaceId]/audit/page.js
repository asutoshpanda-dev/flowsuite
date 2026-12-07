"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api, clearTokens } from "@/lib/api";

function AuditContent() {
    const { workspaceId } = useParams();
    const router = useRouter();
    const base = `/api/workspaces/${workspaceId}`;

    const [members, setMembers] = useState([]);
    const [entries, setEntries] = useState([]);
    const [error, setError] = useState("");
    const [loaded, setLoaded] = useState(false);

    useEffect(() => {
        Promise.all([
            api(`${base}/members`, { auth: true }),
            api(`${base}/audit-logs?limit=100`, { auth: true }),
        ])
            .then(([memberList, logs]) => {
                setMembers(memberList);
                setEntries(logs);
                setLoaded(true);
            })
            .catch((err) => {
                if (err.status === 403) {
                    setError("Only owners and admins can view the audit log.");
                } else if (err.status === 404) {
                    setError("This workspace doesn't exist, or you're not a member of it.");
                } else {
                    clearTokens();
                    router.replace("/login");
                    return;
                }
                setLoaded(true);
            });
    }, [base, router]);

    function actorName(userId) {
        if (userId == null) return "Unknown user";
        const m = members.find((x) => x.userId === userId);
        return m ? m.fullName : "Former member";
    }

    return (
        <main className="mx-auto max-w-4xl p-6">
            <Link href={`/workspaces/${workspaceId}/projects`} className="text-sm underline">
                Back to projects
            </Link>
            <h1 className="mt-4 text-2xl font-semibold">Audit log</h1>

            {!loaded && <p className="mt-4">Loading...</p>}
            {error && <p className="mt-4 text-sm text-red-600">{error}</p>}

            {loaded && !error && entries.length === 0 && <p className="mt-6 text-sm">No activity yet.</p>}

            {loaded && !error && entries.length > 0 && (
                <table className="mt-6 w-full text-left text-sm">
                    <thead>
                    <tr className="border-b">
                        <th className="py-2">When</th>
                        <th>Who</th>
                        <th>Action</th>
                        <th>Item</th>
                    </tr>
                    </thead>
                    <tbody>
                    {entries.map((e) => (
                        <tr key={e.id} className="border-b">
                            <td className="py-2">{e.createdAt.replace("T", " ").slice(0, 19)}</td>
                            <td>{actorName(e.actorUserId)}</td>
                            <td>{e.action}</td>
                            <td>
                                {e.recordType} #{e.recordId}
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            )}
        </main>
    );
}

export default function AuditPage() {
    return (
        <Suspense fallback={<main className="p-6">Loading...</main>}>
            <AuditContent />
        </Suspense>
    );
}
