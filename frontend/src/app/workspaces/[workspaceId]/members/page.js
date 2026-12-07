"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api, clearTokens } from "@/lib/api";

const inputClass = "rounded border bg-white px-3 py-2 text-black";

function actionError(err) {
    const messages = {
        400: "That change isn't allowed.",
        403: "You don't have permission to do that.",
        404: "That workspace or member no longer exists.",
        409: "This person is already a member.",
        402: "The member limit for this plan has been reached.",
    };
    return messages[err.status] || "Something went wrong. Please try again.";
}

function MembersContent(){
    const { workspaceId } = useParams();
    const router = useRouter();
    const base = `/api/workspaces/${workspaceId}`;

    const [me, setMe] = useState(null);
    const [members, setMembers] = useState([]);
    const [error, setError] = useState("");
    const [invite, setInvite] = useState({ email: "", role: "MEMBER" });
    const [inviteLink, setInviteLink] = useState("");

    const myMembership = members.find((m) => m.userId === me?.id);
    const myRole = myMembership?.role;
    const isOwner = myRole === "OWNER";
    const canInvite = isOwner || myRole === "ADMIN";

    function canRemove(member) {
        if (member.role === "OWNER") return false;
        if (isOwner) return true;
        return myRole === "ADMIN" && member.role === "MEMBER";
    }

    async function loadMembers() {
        setMembers(await api(`${base}/members`, { auth: true }));
    }

    useEffect(() => {
        Promise.all([api("/api/me", { auth: true }), api(`${base}/members`, { auth: true })])
            .then(([user, list]) => {
                setMe(user);
                setMembers(list);
            })
            .catch((err) => {
                if (err.status === 404) {
                    setError("This workspace doesn't exist, or you're not a member of it.");
                } else {
                    clearTokens();
                    router.replace("/login");
                }
            });
    }, [base, router]);

    async function changeRole(membershipId, role) {
        setError("");
        try {
            await api(`${base}/members/${membershipId}/role`, { method: "PATCH", body: { role }, auth: true });
            await loadMembers();
        } catch (err) {
            setError(actionError(err));
        }
    }

    async function removeMember(membershipId) {
        if (!window.confirm("Remove this person from the workspace?")) return;
        setError("");
        try {
            await api(`${base}/members/${membershipId}`, { method: "DELETE", auth: true });
            await loadMembers();
        } catch (err) {
            setError(actionError(err));
        }
    }

    async function createInvite(event) {
        event.preventDefault();
        setError("");
        setInviteLink("");
        try {
            const created = await api(`${base}/invitations`, { method: "POST", body: invite, auth: true });
            setInviteLink(created.inviteLink);
            setInvite({ email: "", role: "MEMBER" });
        } catch (err) {
            setError(actionError(err));
        }
    }

    if (!me) {
        return (
            <main className="mx-auto max-w-3xl p-6">
                {error ? <p className="text-red-600">{error}</p> : "Loading..."}
                <Link href="/dashboard" className="mt-4 block underline">
                    Back to dashboard
                </Link>
            </main>
        );
    }

    return (
        <main className="mx-auto max-w-3xl p-6">
            <Link href="/dashboard" className="text-sm underline">
                Back to dashboard
            </Link>
            <h1 className="mt-4 text-2xl font-semibold">Members</h1>
            {error && <p className="mt-4 text-sm text-red-600">{error}</p>}

            <table className="mt-6 w-full text-left text-sm">
                <thead>
                <tr className="border-b">
                    <th className="py-2">Name</th>
                    <th>Email</th>
                    <th>Role</th>
                    <th></th>
                </tr>
                </thead>
                <tbody>
                {members.map((m) => (
                    <tr key={m.membershipId} className="border-b">
                        <td className="py-2">{m.fullName}</td>
                        <td>{m.email}</td>
                        <td>
                            {isOwner && m.role !== "OWNER" ? (
                                <select
                                    className={inputClass}
                                    value={m.role}
                                    onChange={(e) => changeRole(m.membershipId, e.target.value)}
                                >
                                    <option value="ADMIN">Admin</option>
                                    <option value="MEMBER">Member</option>
                                </select>
                            ) : (
                                m.role
                            )}
                        </td>
                        <td>
                            {canRemove(m) && (
                                <button onClick={() => removeMember(m.membershipId)} className="text-red-600 underline">
                                    Remove
                                </button>
                            )}
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>

            {canInvite && (
                <section className="mt-10">
                    <h2 className="text-lg font-semibold">Invite someone</h2>
                    <form onSubmit={createInvite} className="mt-3 flex flex-col gap-3 sm:flex-row">
                        <input
                            className={inputClass}
                            type="email"
                            required
                            placeholder="Email"
                            value={invite.email}
                            onChange={(e) => setInvite((prev) => ({ ...prev, email: e.target.value }))}
                        />
                        <select
                            className={inputClass}
                            value={invite.role}
                            onChange={(e) => setInvite((prev) => ({ ...prev, role: e.target.value }))}
                        >
                            {isOwner && <option value="ADMIN">Admin</option>}
                            <option value="MEMBER">Member</option>
                        </select>
                        <button type="submit" className="rounded bg-black px-3 py-2 text-white">
                            Create invite link
                        </button>
                    </form>

                    {inviteLink && (
                        <div className="mt-4 rounded border p-3 text-sm">
                            <p>Send this link to the invited person. It works once and expires in 7 days.</p>
                            <p className="mt-2 break-all font-mono">{inviteLink}</p>
                        </div>
                    )}
                </section>
            )}
        </main>
    );
}
export default function MembersPage() {
    return (
        <Suspense fallback={<main className="p-6">Loading...</main>}>
            <MembersContent />
        </Suspense>
    );
}