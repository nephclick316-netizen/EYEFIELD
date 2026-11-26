"use client";

import React, { useState } from "react";
import { Heart, MessageCircle, Repeat2, Share, Trash2 } from "lucide-react";
import { motion } from "framer-motion";
import { supabase } from "@/integrations/supabase/client";
import { toast } from "sonner";
import { useNavigate } from "react-router-dom";

interface Echo {
  id: string;
  content: string;
  created_at: string;
  likes_count: number;
  replies_count: number;
  echoes_count: number;
  media_url?: string;
}

interface EchoListProps {
  echoes: Echo[];
  isOwner: boolean;
  onDelete?: (id: string) => void;
}

const EchoList: React.FC<EchoListProps> = ({ echoes, isOwner, onDelete }) => {
  const navigate = useNavigate();
  const [likedEchoes, setLikedEchoes] = useState<Record<string, boolean>>({});
  const [likeCounts, setLikeCounts] = useState<Record<string, number>>({});

  const handleLike = (id: string, initialCount: number) => {
    const isLiked = likedEchoes[id] || false;
    const current = likeCounts[id] !== undefined ? likeCounts[id] : initialCount;
    const nextCount = isLiked ? Math.max(0, current - 1) : current + 1;
    setLikedEchoes(prev => ({ ...prev, [id]: !isLiked }));
    setLikeCounts(prev => ({ ...prev, [id]: nextCount }));
    toast.success(isLiked ? "Like removed" : "Post liked!");
  };

  const handleShare = async (id: string, content: string) => {
    const url = `${window.location.origin}/echo?id=${id}`;
    if (navigator.share) {
      try {
        await navigator.share({ title: "EyeField Echo", text: content, url });
      } catch {}
    } else {
      navigator.clipboard.writeText(url);
      toast.success("Link copied to clipboard!");
    }
  };

  const handleDelete = async (id: string) => {
    try {
      const { error } = await supabase
        .from('posts')
        .delete()
        .eq('id', id);

      if (error) throw error;
      toast.success("Echo deleted");
      onDelete?.(id);
    } catch (error) {
      toast.error("Failed to delete echo");
    }
  };

  if (echoes.length === 0) {
    return (
      <div className="text-center py-20">
        <p className="text-muted-foreground font-medium">No echoes yet</p>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      {echoes.map((echo) => (
        <motion.div
          key={echo.id}
          initial={{ opacity: 0, y: 20 }}
          animate={{ opacity: 1, y: 0 }}
          className="p-6 rounded-[2.5rem] bg-secondary/20 border border-white/5 hover:bg-secondary/30 transition-all group"
        >
          <div className="flex justify-between items-start mb-4">
            <p className="text-sm leading-relaxed flex-1">{echo.content}</p>
            {isOwner && (
              <button 
                onClick={() => handleDelete(echo.id)}
                className="p-2 text-muted-foreground hover:text-red-500 transition-colors opacity-0 group-hover:opacity-100"
              >
                <Trash2 size={18} />
              </button>
            )}
          </div>

          {echo.media_url && (
            <div className="mb-4 rounded-2xl overflow-hidden border border-white/5">
              <img src={echo.media_url} alt="Echo media" className="w-full h-auto object-cover max-h-96" />
            </div>
          )}

          <div className="flex items-center gap-6">
            <button 
              type="button"
              onClick={() => handleLike(echo.id, echo.likes_count)}
              className={`flex items-center gap-2 text-xs font-bold transition-colors ${
                likedEchoes[echo.id] ? "text-red-500" : "text-muted-foreground hover:text-red-500"
              }`}
            >
              <Heart size={18} fill={likedEchoes[echo.id] ? "currentColor" : "none"} />
              <span>{likeCounts[echo.id] !== undefined ? likeCounts[echo.id] : echo.likes_count}</span>
            </button>
            <button 
              type="button"
              onClick={() => navigate("/echo")}
              className="flex items-center gap-2 text-xs font-bold text-muted-foreground hover:text-accent transition-colors"
            >
              <MessageCircle size={18} />
              <span>{echo.replies_count}</span>
            </button>
            <button 
              type="button"
              onClick={() => toast.success("Echo re-posted to your profile!")}
              className="flex items-center gap-2 text-xs font-bold text-muted-foreground hover:text-accent transition-colors"
            >
              <Repeat2 size={18} />
              <span>{echo.echoes_count}</span>
            </button>
            <button 
              type="button"
              onClick={() => handleShare(echo.id, echo.content)}
              className="ml-auto text-muted-foreground hover:text-accent transition-colors"
            >
              <Share size={18} />
            </button>
          </div>
        </motion.div>
      ))}
    </div>
  );
};

export default EchoList;