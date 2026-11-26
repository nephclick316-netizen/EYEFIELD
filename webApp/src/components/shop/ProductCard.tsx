"use client";

import React from "react";
import { motion } from "framer-motion";
import { Star, MoreVertical, Trash2 } from "lucide-react";
import { useNavigate } from "react-router-dom";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
} from "@/components/ui/dropdown-menu";

interface ProductCardProps {
  id: string;
  title: string;
  price: string;
  discountPrice?: string;
  minOrder?: string;
  image: string;
  rating: number;
  reviewsCount?: number;
  isVerified?: boolean;
  isLimited?: boolean;
  canDelete?: boolean;
  onDelete?: (id: string) => void;
}

const ProductCard: React.FC<ProductCardProps> = ({
  id,
  title,
  price,
  discountPrice,
  image,
  rating,
  reviewsCount,
  isLimited,
  canDelete,
  onDelete,
}) => {
  const navigate = useNavigate();

  return (
    <motion.div
      whileTap={{ scale: 0.98 }}
      onClick={() => navigate(`/marketplace/${id}`)}
      className="group relative cursor-pointer overflow-hidden rounded-[22px] border border-border shadow-sm aspect-[3/4] bg-card"
    >
      {/* Full Background Image */}
      <img
        src={image}
        alt={title}
        className="absolute inset-0 w-full h-full object-cover transition-transform duration-500 group-hover:scale-105"
      />

      {/* Orange Price Pill on TOP-RIGHT (matching Android Cascadea design) */}
      <div className="absolute top-2.5 right-2.5 px-2.5 py-1 rounded-full bg-[#FF9800] text-white text-[11px] font-black shadow-md max-w-[65%] truncate">
        {price}
      </div>

      {/* Limited Badge on TOP-LEFT */}
      {(isLimited || discountPrice) && (
        <div className="absolute top-2.5 left-2.5 bg-red-500 text-white px-2.5 py-0.5 rounded-full text-[10px] font-bold shadow">
          Limited
        </div>
      )}

      {/* 3-Dots Delete Product Menu for Seller / Admin */}
      {canDelete && onDelete && (
        <div
          className={`absolute left-2.5 ${isLimited || discountPrice ? "top-9" : "top-2.5"} z-20`}
          onClick={(e) => e.stopPropagation()}
        >
          <DropdownMenu>
            <DropdownMenuTrigger asChild>
              <button
                type="button"
                className="w-7 h-7 rounded-full bg-black/60 text-white flex items-center justify-center hover:bg-black/80"
                aria-label="Product options"
              >
                <MoreVertical size={14} />
              </button>
            </DropdownMenuTrigger>
            <DropdownMenuContent align="start" className="rounded-xl">
              <DropdownMenuItem
                onClick={() => onDelete(id)}
                className="text-destructive font-bold focus:text-destructive gap-2 cursor-pointer"
              >
                <Trash2 size={14} /> Delete Product
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        </div>
      )}

      {/* Bottom Overlay: Title + Real Star Rating & Review Count */}
      <div className="absolute bottom-0 left-0 right-0 bg-gradient-to-t from-black/85 via-black/60 to-transparent p-3 pt-8 flex flex-col gap-1">
        <h3 className="font-bold text-sm line-clamp-2 text-white leading-snug">{title}</h3>
        <div className="flex items-center gap-1 text-amber-400">
          <Star size={11} className="fill-amber-400" />
          <span className="text-[11px] font-semibold">
            {Number(rating || 0).toFixed(1)}
            {reviewsCount !== undefined && <span className="ml-1 opacity-85">({reviewsCount})</span>}
          </span>
        </div>
      </div>
    </motion.div>
  );
};

export default ProductCard;
